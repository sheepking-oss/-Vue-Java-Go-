package model

import (
	"time"

	"gorm.io/gorm"
)

type Notification struct {
	ID              uint           `json:"id" gorm:"primaryKey"`
	Title           string         `json:"title" gorm:"size:255;not null"`
	Content         string         `json:"content" gorm:"type:text"`
	Type            string         `json:"type" gorm:"size:50"`
	Category        string         `json:"category" gorm:"size:50"`
	ReceiverID      uint           `json:"receiver_id" gorm:"index"`
	ReceiverName    string         `json:"receiver_name" gorm:"size:100"`
	SenderID        uint           `json:"sender_id"`
	SenderName      string         `json:"sender_name" gorm:"size:100"`
	ApplicationID   uint           `json:"application_id" gorm:"index"`
	ApplicationNo   string         `json:"application_no" gorm:"size:50"`
	IsRead          bool           `json:"is_read" gorm:"default:false"`
	ReadTime        *time.Time     `json:"read_time"`
	Channels        string         `json:"channels" gorm:"size:255"`
	URL             string         `json:"url" gorm:"size:500"`
	ExtraData       string         `json:"extra_data" gorm:"type:text"`
	CreatedAt       time.Time      `json:"created_at"`
	UpdatedAt       time.Time      `json:"updated_at"`
	DeletedAt       gorm.DeletedAt `json:"-" gorm:"index"`
}

type NotificationType string

const (
	NotificationTypeTodo    NotificationType = "todo"
	NotificationTypeDone    NotificationType = "done"
	NotificationTypeCC      NotificationType = "cc"
	NotificationTypeUrge    NotificationType = "urge"
	NotificationTypeWithdraw NotificationType = "withdraw"
	NotificationTypeTransfer NotificationType = "transfer"
	NotificationTypeAddSign NotificationType = "add_sign"
	NotificationTypeSystem  NotificationType = "system"
)

type NotificationCategory string

const (
	NotificationCategoryApproval NotificationCategory = "approval"
	NotificationCategorySystem   NotificationCategory = "system"
	NotificationCategoryNotice   NotificationCategory = "notice"
)

type NotificationRequest struct {
	Title         string                 `json:"title" binding:"required"`
	Content       string                 `json:"content" binding:"required"`
	Type          string                 `json:"type"`
	Category      string                 `json:"category"`
	ReceiverIDs   []uint                 `json:"receiver_ids" binding:"required"`
	SenderID      uint                   `json:"sender_id"`
	SenderName    string                 `json:"sender_name"`
	ApplicationID uint                   `json:"application_id"`
	ApplicationNo string                 `json:"application_no"`
	Channels      []string               `json:"channels"`
	URL           string                 `json:"url"`
	ExtraData     map[string]interface{} `json:"extra_data"`
}

type BatchNotificationRequest struct {
	Notifications []NotificationRequest `json:"notifications" binding:"required"`
}

type NotificationResponse struct {
	ID            uint       `json:"id"`
	Title         string     `json:"title"`
	Content       string     `json:"content"`
	Type          string     `json:"type"`
	Category      string     `json:"category"`
	SenderID      uint       `json:"sender_id"`
	SenderName    string     `json:"sender_name"`
	ApplicationID uint       `json:"application_id"`
	ApplicationNo string     `json:"application_no"`
	IsRead        bool       `json:"is_read"`
	ReadTime      *time.Time `json:"read_time"`
	URL           string     `json:"url"`
	CreatedAt     time.Time  `json:"created_at"`
}

type UnreadCountResponse struct {
	Total   int            `json:"total"`
	ByType  map[string]int `json:"by_type"`
}

type NotificationListResponse struct {
	List     []NotificationResponse `json:"list"`
	Total    int64                  `json:"total"`
	Page     int                    `json:"page"`
	PageSize int                    `json:"page_size"`
}
