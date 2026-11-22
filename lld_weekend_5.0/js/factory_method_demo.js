// =====================================================================
// TOPIC: Factory Method pattern, shown two ways on the same
// Notification products: (1) a simple factory object selected at
// runtime (NotificationFactory), and (2) the classic subclass-driven
// factory method (NotificationCreator), where each subclass decides
// which product to create.
// =====================================================================

"use strict";

class EmailNotification {
  send(message) {
    console.log(`Email: ${message}`);
  }
}

class SMSNotification {
  send(message) {
    console.log(`SMS: ${message}`);
  }
}

class WhatsappNotification {
  send(message) {
    console.log(`Whatsapp: ${message}`);
  }
}

class EmailNotificationFactory {
  getNotification() {
    return new EmailNotification();
  }
}

class SMSNotificationFactory {
  getNotification() {
    return new SMSNotification();
  }
}

class WhatsappNotificationFactory {
  getNotification() {
    return new WhatsappNotification();
  }
}

class NotificationService {
  setFactory(factory) {
    this.factory = factory;
  }

  sendNotification(message) {
    this.factory.getNotification().send(message);
  }
}

// Classic Factory Method: each concrete creator decides what to build.
class NotificationCreator {
  notifyUser(message) {
    this.createNotification().send(message);
  }
}

class EmailNotificationCreator extends NotificationCreator {
  createNotification() {
    return new EmailNotification();
  }
}

class SMSNotificationCreator extends NotificationCreator {
  createNotification() {
    return new SMSNotification();
  }
}

function main() {
  const service = new NotificationService();

  service.setFactory(new EmailNotificationFactory());
  service.sendNotification("Hello Pradeep!");

  service.setFactory(new SMSNotificationFactory());
  service.sendNotification("Your OTP is 1234");

  service.setFactory(new WhatsappNotificationFactory());
  service.sendNotification("You have a new message");

  // Factory Method (subclass-driven) variant, same products:
  let creator = new EmailNotificationCreator();
  creator.notifyUser("Hello Pradeep!");

  creator = new SMSNotificationCreator();
  creator.notifyUser("Your OTP is 1234");
}

main();
