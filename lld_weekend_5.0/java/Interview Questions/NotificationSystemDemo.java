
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


interface NotificationChannel{
    boolean sendNotification(NotificationRequest request);
} 

class SMSNotification implements  NotificationChannel

class NotificationRequest{
    String clientId;
    String userId; 
    String otherMetadata;
    // userId clientID
    String message; 
}

class Notification{
    String userId;
    String message;
    TemplatePref template; 
}


class NotificationService{
    NotificationDispatcher
    //Queue:
    void submitNotification(NotificationRequest notification){
        queue.add(notification);
    }

    void notificationProcessor(){

        //pull the request from the queue 
        // process the request 
            notificationDispather.send(notification);

    }

}

public class NotificationSystemDemo {
    
}
