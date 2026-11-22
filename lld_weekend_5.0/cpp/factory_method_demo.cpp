// =====================================================================
// TOPIC: Factory Method pattern, shown two ways on the same
// Notification products: (1) a simple factory object selected at
// runtime (NotificationFactory), and (2) the classic subclass-driven
// factory method (NotificationCreator), where each subclass decides
// which product to create.
// =====================================================================

#include <iostream>
#include <memory>
#include <string>

class Notification {
public:
    virtual void send(const std::string& message) = 0;
    virtual ~Notification() = default;
};

class EmailNotification : public Notification {
public:
    void send(const std::string& message) override { std::cout << "Email: " << message << "\n"; }
};

class SMSNotification : public Notification {
public:
    void send(const std::string& message) override { std::cout << "SMS: " << message << "\n"; }
};

class WhatsappNotification : public Notification {
public:
    void send(const std::string& message) override { std::cout << "Whatsapp: " << message << "\n"; }
};

class NotificationFactory {
public:
    virtual std::unique_ptr<Notification> getNotification() = 0;
    virtual ~NotificationFactory() = default;
};

class EmailNotificationFactory : public NotificationFactory {
public:
    std::unique_ptr<Notification> getNotification() override { return std::make_unique<EmailNotification>(); }
};

class SMSNotificationFactory : public NotificationFactory {
public:
    std::unique_ptr<Notification> getNotification() override { return std::make_unique<SMSNotification>(); }
};

class WhatsappNotificationFactory : public NotificationFactory {
public:
    std::unique_ptr<Notification> getNotification() override { return std::make_unique<WhatsappNotification>(); }
};

class NotificationService {
public:
    void setFactory(std::unique_ptr<NotificationFactory> factory) { factory_ = std::move(factory); }

    void sendNotification(const std::string& message) {
        factory_->getNotification()->send(message);
    }

private:
    std::unique_ptr<NotificationFactory> factory_;
};

// Classic Factory Method: each concrete creator decides what to build.
class NotificationCreator {
public:
    virtual std::unique_ptr<Notification> createNotification() = 0;
    virtual ~NotificationCreator() = default;

    void notifyUser(const std::string& message) {
        createNotification()->send(message);
    }
};

class EmailNotificationCreator : public NotificationCreator {
public:
    std::unique_ptr<Notification> createNotification() override { return std::make_unique<EmailNotification>(); }
};

class SMSNotificationCreator : public NotificationCreator {
public:
    std::unique_ptr<Notification> createNotification() override { return std::make_unique<SMSNotification>(); }
};

int main() {
    NotificationService service;

    service.setFactory(std::make_unique<EmailNotificationFactory>());
    service.sendNotification("Hello Pradeep!");

    service.setFactory(std::make_unique<SMSNotificationFactory>());
    service.sendNotification("Your OTP is 1234");

    service.setFactory(std::make_unique<WhatsappNotificationFactory>());
    service.sendNotification("You have a new message");

    // Factory Method (subclass-driven) variant, same products:
    std::unique_ptr<NotificationCreator> creator = std::make_unique<EmailNotificationCreator>();
    creator->notifyUser("Hello Pradeep!");

    creator = std::make_unique<SMSNotificationCreator>();
    creator->notifyUser("Your OTP is 1234");

    return 0;
}
