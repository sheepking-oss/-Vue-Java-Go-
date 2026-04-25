package handler

import (
	"approval-notification/internal/model"
	"approval-notification/internal/service"
	"approval-notification/pkg/logger"
	"net/http"
	"strconv"

	"github.com/gin-gonic/gin"
)

func GetNotificationList(c *gin.Context) {
	userID, exists := c.Get("user_id")
	if !exists {
		c.JSON(http.StatusUnauthorized, gin.H{
			"code":    401,
			"message": "用户未认证",
		})
		return
	}

	page, _ := strconv.Atoi(c.DefaultQuery("page", "1"))
	pageSize, _ := strconv.Atoi(c.DefaultQuery("page_size", "10"))
	isReadStr := c.Query("is_read")
	notificationType := c.Query("type")

	var isRead *bool
	if isReadStr != "" {
		read, _ := strconv.ParseBool(isReadStr)
		isRead = &read
	}

	result, err := service.GetNotificationList(userID.(uint), page, pageSize, isRead, notificationType)
	if err != nil {
		logger.Errorf("Failed to get notification list: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "获取通知列表失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code": 200,
		"data": result,
	})
}

func GetUnreadCount(c *gin.Context) {
	userID, exists := c.Get("user_id")
	if !exists {
		c.JSON(http.StatusUnauthorized, gin.H{
			"code":    401,
			"message": "用户未认证",
		})
		return
	}

	result, err := service.GetUnreadCount(userID.(uint))
	if err != nil {
		logger.Errorf("Failed to get unread count: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "获取未读数量失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code": 200,
		"data": result,
	})
}

func MarkAsRead(c *gin.Context) {
	userID, exists := c.Get("user_id")
	if !exists {
		c.JSON(http.StatusUnauthorized, gin.H{
			"code":    401,
			"message": "用户未认证",
		})
		return
	}

	notificationIDStr := c.Param("id")
	notificationID, err := strconv.ParseUint(notificationIDStr, 10, 32)
	if err != nil {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "无效的通知ID",
		})
		return
	}

	if err := service.MarkAsRead(userID.(uint), uint(notificationID)); err != nil {
		logger.Errorf("Failed to mark as read: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "标记已读失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "操作成功",
	})
}

func MarkAllAsRead(c *gin.Context) {
	userID, exists := c.Get("user_id")
	if !exists {
		c.JSON(http.StatusUnauthorized, gin.H{
			"code":    401,
			"message": "用户未认证",
		})
		return
	}

	if err := service.MarkAllAsRead(userID.(uint)); err != nil {
		logger.Errorf("Failed to mark all as read: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "全部标记已读失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "操作成功",
	})
}

func DeleteNotification(c *gin.Context) {
	userID, exists := c.Get("user_id")
	if !exists {
		c.JSON(http.StatusUnauthorized, gin.H{
			"code":    401,
			"message": "用户未认证",
		})
		return
	}

	notificationIDStr := c.Param("id")
	notificationID, err := strconv.ParseUint(notificationIDStr, 10, 32)
	if err != nil {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "无效的通知ID",
		})
		return
	}

	if err := service.DeleteNotification(userID.(uint), uint(notificationID)); err != nil {
		logger.Errorf("Failed to delete notification: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "删除通知失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "删除成功",
	})
}

func SendNotification(c *gin.Context) {
	var req model.NotificationRequest
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "参数错误: " + err.Error(),
		})
		return
	}

	if err := service.SendNotification(&req); err != nil {
		logger.Errorf("Failed to send notification: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "发送通知失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "发送成功",
	})
}

func BatchSendNotification(c *gin.Context) {
	var req model.BatchNotificationRequest
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "参数错误: " + err.Error(),
		})
		return
	}

	if err := service.BatchSendNotifications(req.Notifications); err != nil {
		logger.Errorf("Failed to batch send notifications: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "批量发送通知失败",
		})
		return
	}

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "批量发送成功",
	})
}

func InvalidateByApplicationId(c *gin.Context) {
	var req map[string]interface{}
	if err := c.ShouldBindJSON(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "参数错误: " + err.Error(),
		})
		return
	}

	applicationIDVal, ok := req["applicationId"]
	if !ok {
		c.JSON(http.StatusBadRequest, gin.H{
			"code":    400,
			"message": "缺少 applicationId 参数",
		})
		return
	}

	var applicationID uint
	switch v := applicationIDVal.(type) {
	case float64:
		applicationID = uint(v)
	case int:
		applicationID = uint(v)
	case int64:
		applicationID = uint(v)
	}

	action, _ := req["action"].(string)

	count, err := service.InvalidateNotificationsByApplicationId(applicationID, action)
	if err != nil {
		logger.Errorf("Failed to invalidate notifications: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{
			"code":    500,
			"message": "失效通知失败",
		})
		return
	}

	logger.Infof("Invalidated %d notifications for application %d, action: %s", count, applicationID, action)

	c.JSON(http.StatusOK, gin.H{
		"code":    200,
		"message": "失效成功",
		"data": map[string]interface{}{
			"count":         count,
			"applicationId": applicationID,
			"action":        action,
		},
	})
}
