// =====================================================================
// TOPIC: Factory Method pattern, shown two ways on the same
// Notification products: (1) a simple factory selected at runtime
// (NotificationFactory), and (2) the classic subclass-driven factory
// method (NotificationCreator), where each concrete creator decides
// which product to create.
// =====================================================================

package main

import "fmt"

type Notification interface {
	Send(message string)
}

type EmailNotification struct{}

func (EmailNotification) Send(message string) { fmt.Println("Email: " + message) }

type SMSNotification struct{}

func (SMSNotification) Send(message string) { fmt.Println("SMS: " + message) }

type WhatsappNotification struct{}

func (WhatsappNotification) Send(message string) { fmt.Println("Whatsapp: " + message) }

type NotificationFactory interface {
	GetNotification() Notification
}

type EmailNotificationFactory struct{}

func (EmailNotificationFactory) GetNotification() Notification { return EmailNotification{} }

type SMSNotificationFactory struct{}

func (SMSNotificationFactory) GetNotification() Notification { return SMSNotification{} }

type WhatsappNotificationFactory struct{}

func (WhatsappNotificationFactory) GetNotification() Notification { return WhatsappNotification{} }

type NotificationService struct {
	factory NotificationFactory
}

func (s *NotificationService) SetFactory(factory NotificationFactory) {
	s.factory = factory
}

func (s *NotificationService) SendNotification(message string) {
	s.factory.GetNotification().Send(message)
}

// Classic Factory Method: each concrete creator decides what to build.
type NotificationCreator interface {
	CreateNotification() Notification
}

func NotifyUser(creator NotificationCreator, message string) {
	creator.CreateNotification().Send(message)
}

type EmailNotificationCreator struct{}

func (EmailNotificationCreator) CreateNotification() Notification { return EmailNotification{} }

type SMSNotificationCreator struct{}

func (SMSNotificationCreator) CreateNotification() Notification { return SMSNotification{} }

func main() {
	service := &NotificationService{}

	service.SetFactory(EmailNotificationFactory{})
	service.SendNotification("Hello Pradeep!")

	service.SetFactory(SMSNotificationFactory{})
	service.SendNotification("Your OTP is 1234")

	service.SetFactory(WhatsappNotificationFactory{})
	service.SendNotification("You have a new message")

	// Factory Method (subclass-driven) variant, same products:
	var creator NotificationCreator = EmailNotificationCreator{}
	NotifyUser(creator, "Hello Pradeep!")

	creator = SMSNotificationCreator{}
	NotifyUser(creator, "Your OTP is 1234")
}
