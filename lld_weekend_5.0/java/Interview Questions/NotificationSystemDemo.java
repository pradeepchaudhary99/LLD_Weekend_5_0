
/*
Functional Requirements:
Clients should be able to send notification 
System should support multiple types of channels: Email, Push, SMS : Extensible Design 
System should allow to configure notification preferences 
System should support template registry 

--> 
Retry logic using decorator design pattern 
Asynchronously sending the notifications / dispatching the notification 



Non-Functional: 
    Thread-safety 
    low latency 
    duplicate notification 
    Reliable notification delivery >= 1


Core Entities:
    User
    NotificationRequest 
    Notification
    NotificationChannel 
        SMSNotificatioNChannerl
        PushNotificationChannel 
        EmailNotificationChannel
    NotificationTemplateRepository
    NotificationService 
    UserPreferenceRepository 
    NotificationDispatcher

    


*/


import java.util.*;
import java.util.concurrent.*;

enum ChannelType {
    EMAIL, SMS, PUSH
}

class NotificationRequest {
    String requestId;
    String clientId;
    String userId;
    String templateId;
    Map<String, String> params;

    NotificationRequest(String requestId, String clientId, String userId, String templateId, Map<String, String> params) {
        this.requestId = requestId;
        this.clientId = clientId;
        this.userId = userId;
        this.templateId = templateId;
        this.params = params;
    }
}

class Notification {
    String userId;
    String message;
    ChannelType channelType;

    Notification(String userId, String message, ChannelType channelType) {
        this.userId = userId;
        this.message = message;
        this.channelType = channelType;
    }
}

interface NotificationChannel {
    ChannelType getType();

    boolean sendNotification(Notification notification);
}

class EmailNotificationChannel implements NotificationChannel {
    public ChannelType getType() {
        return ChannelType.EMAIL;
    }

    public boolean sendNotification(Notification notification) {
        System.out.println("  [EMAIL] to " + notification.userId + ": " + notification.message);
        return true;
    }
}

class SMSNotificationChannel implements NotificationChannel {
    public ChannelType getType() {
        return ChannelType.SMS;
    }

    public boolean sendNotification(Notification notification) {
        System.out.println("  [SMS] to " + notification.userId + ": " + notification.message);
        return true;
    }
}

// Fails the first `failures` attempts to demonstrate the retry decorator
class PushNotificationChannel implements NotificationChannel {
    private int failures;

    PushNotificationChannel(int failures) {
        this.failures = failures;
    }

    public ChannelType getType() {
        return ChannelType.PUSH;
    }

    public boolean sendNotification(Notification notification) {
        if (failures > 0) {
            failures--;
            System.out.println("  [PUSH] to " + notification.userId + " failed");
            return false;
        }
        System.out.println("  [PUSH] to " + notification.userId + ": " + notification.message);
        return true;
    }
}

// Decorator: retries the wrapped channel up to maxAttempts times
class RetryNotificationChannel implements NotificationChannel {
    private final NotificationChannel channel;
    private final int maxAttempts;

    RetryNotificationChannel(NotificationChannel channel, int maxAttempts) {
        this.channel = channel;
        this.maxAttempts = maxAttempts;
    }

    public ChannelType getType() {
        return channel.getType();
    }

    public boolean sendNotification(Notification notification) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (channel.sendNotification(notification)) {
                return true;
            }
            System.out.println("  retry " + attempt + "/" + maxAttempts + " for " + channel.getType());
        }
        return false;
    }
}

class NotificationTemplateRepository {
    private final Map<String, String> templates = new HashMap<>();

    void addTemplate(String templateId, String template) {
        templates.put(templateId, template);
    }

    String render(String templateId, Map<String, String> params) {
        String message = templates.get(templateId);
        if (message == null) {
            throw new IllegalArgumentException("Unknown template: " + templateId);
        }
        for (Map.Entry<String, String> entry : params.entrySet()) {
            message = message.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return message;
    }
}

class UserPreferenceRepository {
    private final Map<String, Set<ChannelType>> preferences = new ConcurrentHashMap<>();

    void setPreferences(String userId, Set<ChannelType> channels) {
        preferences.put(userId, channels);
    }

    Set<ChannelType> getPreferences(String userId) {
        return preferences.getOrDefault(userId, EnumSet.of(ChannelType.EMAIL));
    }
}

class NotificationDispatcher {
    private final Map<ChannelType, NotificationChannel> channels = new EnumMap<>(ChannelType.class);

    void registerChannel(NotificationChannel channel) {
        channels.put(channel.getType(), channel);
    }

    void send(Notification notification) {
        NotificationChannel channel = channels.get(notification.channelType);
        if (channel == null) {
            System.out.println("  No channel registered for " + notification.channelType);
            return;
        }
        if (!channel.sendNotification(notification)) {
            System.out.println("  Giving up on " + notification.channelType + " for " + notification.userId);
        }
    }
}

class NotificationService {
    private static final NotificationRequest STOP = new NotificationRequest(null, null, null, null, null);

    private final NotificationTemplateRepository templateRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final NotificationDispatcher dispatcher;
    private final BlockingQueue<NotificationRequest> queue = new LinkedBlockingQueue<>();
    private final Set<String> processedRequests = ConcurrentHashMap.newKeySet();
    private final Thread worker = new Thread(this::notificationProcessor);

    NotificationService(NotificationTemplateRepository templateRepository, UserPreferenceRepository preferenceRepository,
            NotificationDispatcher dispatcher) {
        this.templateRepository = templateRepository;
        this.preferenceRepository = preferenceRepository;
        this.dispatcher = dispatcher;
    }

    void start() {
        worker.start();
    }

    void submitNotification(NotificationRequest request) {
        if (!processedRequests.add(request.requestId)) {
            System.out.println("Duplicate request ignored: " + request.requestId);
            return;
        }
        queue.add(request);
    }

    void notificationProcessor() {
        try {
            while (true) {
                NotificationRequest request = queue.take();
                if (request == STOP) {
                    return;
                }
                System.out.println("Processing " + request.requestId + " from " + request.clientId);
                String message = templateRepository.render(request.templateId, request.params);
                for (ChannelType type : preferenceRepository.getPreferences(request.userId)) {
                    dispatcher.send(new Notification(request.userId, message, type));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    void shutdown() throws InterruptedException {
        queue.add(STOP);
        worker.join();
    }
}

public class NotificationSystemDemo {
    public static void main(String[] args) throws InterruptedException {
        NotificationTemplateRepository templates = new NotificationTemplateRepository();
        templates.addTemplate("WELCOME", "Welcome {name}!");
        templates.addTemplate("OTP", "Your OTP is {otp}");

        UserPreferenceRepository preferences = new UserPreferenceRepository();
        preferences.setPreferences("alice", EnumSet.of(ChannelType.EMAIL, ChannelType.SMS));
        preferences.setPreferences("bob", EnumSet.of(ChannelType.PUSH));

        NotificationDispatcher dispatcher = new NotificationDispatcher();
        dispatcher.registerChannel(new RetryNotificationChannel(new EmailNotificationChannel(), 3));
        dispatcher.registerChannel(new RetryNotificationChannel(new SMSNotificationChannel(), 3));
        dispatcher.registerChannel(new RetryNotificationChannel(new PushNotificationChannel(2), 3));

        NotificationService service = new NotificationService(templates, preferences, dispatcher);

        service.submitNotification(new NotificationRequest("r1", "app-1", "alice", "WELCOME", Map.of("name", "Alice")));
        service.submitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP", Map.of("otp", "4821")));
        service.submitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP", Map.of("otp", "4821")));
        service.submitNotification(new NotificationRequest("r3", "app-2", "carol", "WELCOME", Map.of("name", "Carol")));

        service.start();
        service.shutdown();
    }
}
