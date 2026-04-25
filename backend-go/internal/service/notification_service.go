package service

import (
	"approval-notification/internal/config"
	"approval-notification/internal/model"
	"approval-notification/pkg/logger"
	"context"
	"encoding/json"
	"fmt"
	"strings"
	"sync"
	"time"

	"github.com/rabbitmq/amqp091-go"
	"gorm.io/gorm"
)

var (
	notificationQueue = make(chan model.NotificationRequest, 1000)
	stopChan          = make(chan struct{})
	wg                sync.WaitGroup
)

func InitNotificationService() error {
	go processNotificationQueue()
	go consumeFromRabbitMQ()

	logger.Info("Notification service initialized")
	return nil
}

func StopNotificationService() {
	close(stopChan)
	wg.Wait()
	logger.Info("Notification service stopped")
}

func SendNotification(req *model.NotificationRequest) error {
	if len(req.ReceiverIDs) == 0 {
		return fmt.Errorf("no receivers specified")
	}

	extraDataJSON, _ := json.Marshal(req.ExtraData)
	channelsJSON, _ := json.Marshal(req.Channels)

	for _, receiverID := range req.ReceiverIDs {
		notification := model.Notification{
			Title:         req.Title,
			Content:       req.Content,
			Type:          req.Type,
			Category:      req.Category,
			ReceiverID:    receiverID,
			SenderID:      req.SenderID,
			SenderName:    req.SenderName,
			ApplicationID: req.ApplicationID,
			ApplicationNo: req.ApplicationNo,
			Channels:      string(channelsJSON),
			URL:           req.URL,
			ExtraData:     string(extraDataJSON),
			IsRead:        false,
		}

		if err := config.DB.Create(&notification).Error; err != nil {
			logger.Errorf("Failed to create notification: %v", err)
			continue
		}

		go pushToRedis(receiverID, &notification)
		go sendToChannels(&notification, req.Channels)
	}

	return nil
}

func BatchSendNotifications(reqs []model.NotificationRequest) error {
	for _, req := range reqs {
		if err := SendNotification(&req); err != nil {
			logger.Errorf("Failed to send notification: %v", err)
		}
	}
	return nil
}

func GetNotificationList(userID uint, page, pageSize int, isRead *bool, notificationType string) (*model.NotificationListResponse, error) {
	var notifications []model.Notification
	var total int64

	query := config.DB.Model(&model.Notification{}).Where("receiver_id = ?", userID)

	if isRead != nil {
		query = query.Where("is_read = ?", *isRead)
	}

	if notificationType != "" {
		query = query.Where("type = ?", notificationType)
	}

	if err := query.Count(&total).Error; err != nil {
		return nil, err
	}

	offset := (page - 1) * pageSize
	if err := query.Offset(offset).Limit(pageSize).Order("created_at DESC").Find(&notifications).Error; err != nil {
		return nil, err
	}

	var list []model.NotificationResponse
	for _, n := range notifications {
		list = append(list, model.NotificationResponse{
			ID:            n.ID,
			Title:         n.Title,
			Content:       n.Content,
			Type:          n.Type,
			Category:      n.Category,
			SenderID:      n.SenderID,
			SenderName:    n.SenderName,
			ApplicationID: n.ApplicationID,
			ApplicationNo: n.ApplicationNo,
			IsRead:        n.IsRead,
			ReadTime:      n.ReadTime,
			URL:           n.URL,
			CreatedAt:     n.CreatedAt,
		})
	}

	return &model.NotificationListResponse{
		List:     list,
		Total:    total,
		Page:     page,
		PageSize: pageSize,
	}, nil
}

func GetUnreadCount(userID uint) (*model.UnreadCountResponse, error) {
	var total int64
	byType := make(map[string]int)

	if err := config.DB.Model(&model.Notification{}).
		Where("receiver_id = ? AND is_read = ?", userID, false).
		Count(&total).Error; err != nil {
		return nil, err
	}

	type typeCount struct {
		Type  string
		Count int64
	}

	var results []typeCount
	if err := config.DB.Model(&model.Notification{}).
		Select("type, count(*) as count").
		Where("receiver_id = ? AND is_read = ?", userID, false).
		Group("type").
		Scan(&results).Error; err != nil {
		return nil, err
	}

	for _, r := range results {
		byType[r.Type] = int(r.Count)
	}

	return &model.UnreadCountResponse{
		Total:  int(total),
		ByType: byType,
	}, nil
}

func MarkAsRead(userID uint, notificationID uint) error {
	result := config.DB.Model(&model.Notification{}).
		Where("id = ? AND receiver_id = ?", notificationID, userID).
		Updates(map[string]interface{}{
			"is_read":   true,
			"read_time": time.Now(),
		})

	if result.RowsAffected == 0 {
		return gorm.ErrRecordNotFound
	}

	return result.Error
}

func MarkAllAsRead(userID uint) error {
	return config.DB.Model(&model.Notification{}).
		Where("receiver_id = ? AND is_read = ?", userID, false).
		Updates(map[string]interface{}{
			"is_read":   true,
			"read_time": time.Now(),
		}).Error
}

func DeleteNotification(userID uint, notificationID uint) error {
	result := config.DB.Where("id = ? AND receiver_id = ?", notificationID, userID).
		Delete(&model.Notification{})

	if result.RowsAffected == 0 {
		return gorm.ErrRecordNotFound
	}

	return result.Error
}

func processNotificationQueue() {
	wg.Add(1)
	defer wg.Done()

	for {
		select {
		case req := <-notificationQueue:
			if err := SendNotification(&req); err != nil {
				logger.Errorf("Failed to process notification: %v", err)
			}
		case <-stopChan:
			return
		}
	}
}

func consumeFromRabbitMQ() {
	if config.RabbitMQChannel == nil {
		return
	}

	wg.Add(1)
	defer wg.Done()

	msgs, err := config.RabbitMQChannel.Consume(
		"approval_notification",
		"",
		true,
		false,
		false,
		false,
		nil,
	)
	if err != nil {
		logger.Errorf("Failed to consume from RabbitMQ: %v", err)
		return
	}

	for {
		select {
		case msg := <-msgs:
			var req model.NotificationRequest
			if err := json.Unmarshal(msg.Body, &req); err != nil {
				logger.Errorf("Failed to unmarshal notification: %v", err)
				continue
			}
			if err := SendNotification(&req); err != nil {
				logger.Errorf("Failed to send notification: %v", err)
			}
		case <-stopChan:
			return
		}
	}
}

func pushToRedis(userID uint, notification *model.Notification) {
	if config.RedisClient == nil {
		return
	}

	ctx := context.Background()
	key := fmt.Sprintf("notification:unread:%d", userID)

	data, _ := json.Marshal(notification)
	config.RedisClient.LPush(ctx, key, data)
	config.RedisClient.LTrim(ctx, key, 0, 99)
}

func sendToChannels(notification *model.Notification, channels []string) {
	for _, channel := range channels {
		switch strings.ToLower(channel) {
		case "email":
			go sendEmailNotification(notification)
		case "sms":
			go sendSMSNotification(notification)
		case "in_app":
		default:
			logger.Warnf("Unknown notification channel: %s", channel)
		}
	}
}

func sendEmailNotification(notification *model.Notification) {
	logger.Infof("Sending email notification to user %d: %s", notification.ReceiverID, notification.Title)
}

func sendSMSNotification(notification *model.Notification) {
	logger.Infof("Sending SMS notification to user %d: %s", notification.ReceiverID, notification.Title)
}

func PublishToRabbitMQ(req *model.NotificationRequest) error {
	if config.RabbitMQChannel == nil {
		return fmt.Errorf("RabbitMQ not initialized")
	}

	body, err := json.Marshal(req)
	if err != nil {
		return err
	}

	ctx, cancel := context.WithTimeout(context.Background(), 5*time.Second)
	defer cancel()

	return config.RabbitMQChannel.PublishWithContext(
		ctx,
		"",
		"approval_notification",
		false,
		false,
		amqp091.Publishing{
			ContentType: "application/json",
			Body:        body,
		},
	)
}

func InvalidateNotificationsByApplicationId(applicationID uint, action string) (int64, error) {
	result := config.DB.Model(&model.Notification{}).
		Where("application_id = ? AND is_read = ?", applicationID, false).
		Updates(map[string]interface{}{
			"is_read":   true,
			"read_time": time.Now(),
		})

	if result.Error != nil {
		return 0, result.Error
	}

	if config.RedisClient != nil {
		ctx := context.Background()
		keyPattern := fmt.Sprintf("notification:unread:*")
		keys, err := config.RedisClient.Keys(ctx, keyPattern).Result()
		if err == nil {
			for _, key := range keys {
				config.RedisClient.Del(ctx, key)
			}
		}
	}

	logger.Infof("Invalidated %d notifications for application %d, action: %s", result.RowsAffected, applicationID, action)
	return result.RowsAffected, nil
}
