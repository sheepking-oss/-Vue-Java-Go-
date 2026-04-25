package main

import (
	"log"
	"os"
	"os/signal"
	"syscall"

	"approval-notification/internal/config"
	"approval-notification/internal/handler"
	"approval-notification/internal/middleware"
	"approval-notification/internal/service"
	"approval-notification/pkg/logger"

	"github.com/gin-gonic/gin"
)

func main() {
	if err := config.InitConfig(); err != nil {
		log.Fatalf("Failed to initialize config: %v", err)
	}

	if err := logger.InitLogger(config.AppConfig.Log); err != nil {
		log.Fatalf("Failed to initialize logger: %v", err)
	}

	if err := config.InitDatabase(); err != nil {
		logger.Fatalf("Failed to initialize database: %v", err)
	}

	if err := config.InitRedis(); err != nil {
		logger.Fatalf("Failed to initialize redis: %v", err)
	}

	if err := config.InitRabbitMQ(); err != nil {
		logger.Warnf("Failed to initialize RabbitMQ: %v", err)
	}

	if err := service.InitNotificationService(); err != nil {
		logger.Fatalf("Failed to initialize notification service: %v", err)
	}

	gin.SetMode(config.AppConfig.Server.Mode)
	r := gin.Default()

	r.Use(middleware.Cors())
	r.Use(middleware.Logger())
	r.Use(middleware.Recovery())

	apiV1 := r.Group("/api/v1")
	{
		auth := apiV1.Group("/notification")
		auth.Use(middleware.JWTAuth())
		{
			auth.GET("/list", handler.GetNotificationList)
			auth.GET("/unread-count", handler.GetUnreadCount)
			auth.PUT("/read/:id", handler.MarkAsRead)
			auth.PUT("/read-all", handler.MarkAllAsRead)
			auth.DELETE("/:id", handler.DeleteNotification)
		}

		internal := apiV1.Group("/internal")
		internal.Use(middleware.InternalAuth())
		{
			internal.POST("/send", handler.SendNotification)
			internal.POST("/batch-send", handler.BatchSendNotification)
			internal.POST("/invalidate", handler.InvalidateByApplicationId)
		}
	}

	go func() {
		logger.Infof("Server starting on port %d", config.AppConfig.Server.Port)
		if err := r.Run(":" + string(rune(config.AppConfig.Server.Port))); err != nil {
			logger.Fatalf("Failed to start server: %v", err)
		}
	}()

	quit := make(chan os.Signal, 1)
	signal.Notify(quit, syscall.SIGINT, syscall.SIGTERM)
	<-quit

	logger.Info("Shutting down server...")

	service.StopNotificationService()
	config.CloseDatabase()
	config.CloseRedis()
	config.CloseRabbitMQ()

	logger.Info("Server exited")
}
