// =====================================================================
// TOPIC: Notification system (LLD interview question).
// Clients submit NotificationRequests; a worker thread pulls them from a
// queue, renders the template, looks up the user's channel preferences
// and hands each Notification to the dispatcher. Channels (Email, SMS,
// Push) are extensible, and RetryNotificationChannel is a decorator
// adding retries. Duplicate request ids are ignored.
//
// C++ note: Java's BlockingQueue becomes a std::queue guarded by a mutex
// and condition_variable (a null-id request is the STOP sentinel);
// EnumSet becomes std::set<ChannelType>, ordered by enum value like
// Java's declaration order. Decorated channels are held by shared_ptr.
// =====================================================================

#include <condition_variable>
#include <iostream>
#include <map>
#include <memory>
#include <mutex>
#include <queue>
#include <set>
#include <stdexcept>
#include <string>
#include <thread>

enum class ChannelType { EMAIL, SMS, PUSH };

static std::string channelName(ChannelType type) {
    switch (type) {
        case ChannelType::EMAIL: return "EMAIL";
        case ChannelType::SMS: return "SMS";
        default: return "PUSH";
    }
}

struct NotificationRequest {
    std::string requestId;
    std::string clientId;
    std::string userId;
    std::string templateId;
    std::map<std::string, std::string> params;
};

struct Notification {
    std::string userId;
    std::string message;
    ChannelType channelType;
};

class NotificationChannel {
public:
    virtual ~NotificationChannel() = default;
    virtual ChannelType getType() const = 0;
    virtual bool sendNotification(const Notification& notification) = 0;
};

class EmailNotificationChannel : public NotificationChannel {
public:
    ChannelType getType() const override { return ChannelType::EMAIL; }
    bool sendNotification(const Notification& n) override {
        std::cout << "  [EMAIL] to " << n.userId << ": " << n.message << "\n";
        return true;
    }
};

class SMSNotificationChannel : public NotificationChannel {
public:
    ChannelType getType() const override { return ChannelType::SMS; }
    bool sendNotification(const Notification& n) override {
        std::cout << "  [SMS] to " << n.userId << ": " << n.message << "\n";
        return true;
    }
};

// Fails the first `failures` attempts to demonstrate the retry decorator
class PushNotificationChannel : public NotificationChannel {
    int failures_;

public:
    explicit PushNotificationChannel(int failures) : failures_(failures) {}
    ChannelType getType() const override { return ChannelType::PUSH; }
    bool sendNotification(const Notification& n) override {
        if (failures_ > 0) {
            failures_--;
            std::cout << "  [PUSH] to " << n.userId << " failed\n";
            return false;
        }
        std::cout << "  [PUSH] to " << n.userId << ": " << n.message << "\n";
        return true;
    }
};

// Decorator: retries the wrapped channel up to maxAttempts times
class RetryNotificationChannel : public NotificationChannel {
    std::shared_ptr<NotificationChannel> channel_;
    int maxAttempts_;

public:
    RetryNotificationChannel(std::shared_ptr<NotificationChannel> channel, int maxAttempts)
        : channel_(std::move(channel)), maxAttempts_(maxAttempts) {}
    ChannelType getType() const override { return channel_->getType(); }
    bool sendNotification(const Notification& n) override {
        for (int attempt = 1; attempt <= maxAttempts_; attempt++) {
            if (channel_->sendNotification(n)) {
                return true;
            }
            std::cout << "  retry " << attempt << "/" << maxAttempts_ << " for "
                      << channelName(channel_->getType()) << "\n";
        }
        return false;
    }
};

class NotificationTemplateRepository {
    std::map<std::string, std::string> templates_;

public:
    void addTemplate(const std::string& id, const std::string& tmpl) { templates_[id] = tmpl; }

    std::string render(const std::string& id, const std::map<std::string, std::string>& params) const {
        auto it = templates_.find(id);
        if (it == templates_.end()) {
            throw std::invalid_argument("Unknown template: " + id);
        }
        std::string message = it->second;
        for (const auto& [key, value] : params) {
            std::string token = "{" + key + "}";
            for (size_t pos = message.find(token); pos != std::string::npos; pos = message.find(token, pos + value.size())) {
                message.replace(pos, token.size(), value);
            }
        }
        return message;
    }
};

class UserPreferenceRepository {
    std::map<std::string, std::set<ChannelType>> preferences_;
    mutable std::mutex mutex_;

public:
    void setPreferences(const std::string& userId, std::set<ChannelType> channels) {
        std::lock_guard<std::mutex> lock(mutex_);
        preferences_[userId] = std::move(channels);
    }

    std::set<ChannelType> getPreferences(const std::string& userId) const {
        std::lock_guard<std::mutex> lock(mutex_);
        auto it = preferences_.find(userId);
        return it == preferences_.end() ? std::set<ChannelType>{ChannelType::EMAIL} : it->second;
    }
};

class NotificationDispatcher {
    std::map<ChannelType, std::shared_ptr<NotificationChannel>> channels_;

public:
    void registerChannel(std::shared_ptr<NotificationChannel> channel) {
        channels_[channel->getType()] = channel;
    }

    void send(const Notification& n) {
        auto it = channels_.find(n.channelType);
        if (it == channels_.end()) {
            std::cout << "  No channel registered for " << channelName(n.channelType) << "\n";
            return;
        }
        if (!it->second->sendNotification(n)) {
            std::cout << "  Giving up on " << channelName(n.channelType) << " for " << n.userId << "\n";
        }
    }
};

class NotificationService {
    NotificationTemplateRepository& templateRepository_;
    UserPreferenceRepository& preferenceRepository_;
    NotificationDispatcher& dispatcher_;
    std::queue<NotificationRequest> queue_;
    std::set<std::string> processedRequests_;
    std::mutex mutex_;
    std::condition_variable cv_;
    std::thread worker_;

public:
    NotificationService(NotificationTemplateRepository& t, UserPreferenceRepository& p, NotificationDispatcher& d)
        : templateRepository_(t), preferenceRepository_(p), dispatcher_(d) {}

    void start() { worker_ = std::thread(&NotificationService::notificationProcessor, this); }

    void submitNotification(const NotificationRequest& request) {
        {
            std::lock_guard<std::mutex> lock(mutex_);
            if (!processedRequests_.insert(request.requestId).second) {
                std::cout << "Duplicate request ignored: " << request.requestId << "\n";
                return;
            }
            queue_.push(request);
        }
        cv_.notify_one();
    }

    void notificationProcessor() {
        while (true) {
            NotificationRequest request;
            {
                std::unique_lock<std::mutex> lock(mutex_);
                cv_.wait(lock, [this] { return !queue_.empty(); });
                request = queue_.front();
                queue_.pop();
            }
            if (request.requestId.empty()) {
                return;
            }
            std::cout << "Processing " << request.requestId << " from " << request.clientId << "\n";
            std::string message = templateRepository_.render(request.templateId, request.params);
            for (ChannelType type : preferenceRepository_.getPreferences(request.userId)) {
                dispatcher_.send(Notification{request.userId, message, type});
            }
        }
    }

    void shutdown() {
        {
            std::lock_guard<std::mutex> lock(mutex_);
            queue_.push(NotificationRequest{});
        }
        cv_.notify_one();
        worker_.join();
    }
};

int main() {
    NotificationTemplateRepository templates;
    templates.addTemplate("WELCOME", "Welcome {name}!");
    templates.addTemplate("OTP", "Your OTP is {otp}");

    UserPreferenceRepository preferences;
    preferences.setPreferences("alice", {ChannelType::EMAIL, ChannelType::SMS});
    preferences.setPreferences("bob", {ChannelType::PUSH});

    NotificationDispatcher dispatcher;
    dispatcher.registerChannel(std::make_shared<RetryNotificationChannel>(std::make_shared<EmailNotificationChannel>(), 3));
    dispatcher.registerChannel(std::make_shared<RetryNotificationChannel>(std::make_shared<SMSNotificationChannel>(), 3));
    dispatcher.registerChannel(std::make_shared<RetryNotificationChannel>(std::make_shared<PushNotificationChannel>(2), 3));

    NotificationService service(templates, preferences, dispatcher);

    service.submitNotification({"r1", "app-1", "alice", "WELCOME", {{"name", "Alice"}}});
    service.submitNotification({"r2", "app-1", "bob", "OTP", {{"otp", "4821"}}});
    service.submitNotification({"r2", "app-1", "bob", "OTP", {{"otp", "4821"}}});
    service.submitNotification({"r3", "app-2", "carol", "WELCOME", {{"name", "Carol"}}});

    service.start();
    service.shutdown();
    return 0;
}
