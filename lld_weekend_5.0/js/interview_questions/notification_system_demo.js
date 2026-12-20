// =====================================================================
// TOPIC: Notification system (LLD interview question).
// Clients submit NotificationRequests; a worker pulls them from a queue,
// renders the template, looks up the user's channel preferences and hands
// each Notification to the dispatcher. Channels (Email, SMS, Push) are
// extensible, and RetryNotificationChannel is a decorator adding retries.
// Duplicate request ids are ignored.
//
// JS note: Java's worker thread + BlockingQueue become a plain array queue
// drained by start() on the single-threaded event loop; EnumSet order is
// kept by sorting on the enum's declaration index. Enums are frozen
// objects.
// =====================================================================

"use strict";

const ChannelType = Object.freeze({ EMAIL: "EMAIL", SMS: "SMS", PUSH: "PUSH" });
const CHANNEL_ORDER = [ChannelType.EMAIL, ChannelType.SMS, ChannelType.PUSH];

class NotificationRequest {
  constructor(requestId, clientId, userId, templateId, params) {
    this.requestId = requestId;
    this.clientId = clientId;
    this.userId = userId;
    this.templateId = templateId;
    this.params = params;
  }
}

class Notification {
  constructor(userId, message, channelType) {
    this.userId = userId;
    this.message = message;
    this.channelType = channelType;
  }
}

class NotificationChannel {
  constructor() {
    if (new.target === NotificationChannel) {
      throw new TypeError("NotificationChannel is abstract");
    }
  }
  getType() { throw new Error("not implemented"); }
  sendNotification(notification) { throw new Error("not implemented"); }
}

class EmailNotificationChannel extends NotificationChannel {
  getType() { return ChannelType.EMAIL; }
  sendNotification(notification) {
    console.log(`  [EMAIL] to ${notification.userId}: ${notification.message}`);
    return true;
  }
}

class SMSNotificationChannel extends NotificationChannel {
  getType() { return ChannelType.SMS; }
  sendNotification(notification) {
    console.log(`  [SMS] to ${notification.userId}: ${notification.message}`);
    return true;
  }
}

// Fails the first `failures` attempts to demonstrate the retry decorator
class PushNotificationChannel extends NotificationChannel {
  constructor(failures) {
    super();
    this.failures = failures;
  }
  getType() { return ChannelType.PUSH; }
  sendNotification(notification) {
    if (this.failures > 0) {
      this.failures--;
      console.log(`  [PUSH] to ${notification.userId} failed`);
      return false;
    }
    console.log(`  [PUSH] to ${notification.userId}: ${notification.message}`);
    return true;
  }
}

// Decorator: retries the wrapped channel up to maxAttempts times
class RetryNotificationChannel extends NotificationChannel {
  constructor(channel, maxAttempts) {
    super();
    this.channel = channel;
    this.maxAttempts = maxAttempts;
  }
  getType() { return this.channel.getType(); }
  sendNotification(notification) {
    for (let attempt = 1; attempt <= this.maxAttempts; attempt++) {
      if (this.channel.sendNotification(notification)) {
        return true;
      }
      console.log(`  retry ${attempt}/${this.maxAttempts} for ${this.channel.getType()}`);
    }
    return false;
  }
}

class NotificationTemplateRepository {
  constructor() {
    this.templates = new Map();
  }
  addTemplate(templateId, template) {
    this.templates.set(templateId, template);
  }
  render(templateId, params) {
    let message = this.templates.get(templateId);
    if (message === undefined) {
      throw new Error(`Unknown template: ${templateId}`);
    }
    for (const [key, value] of Object.entries(params)) {
      message = message.split(`{${key}}`).join(value);
    }
    return message;
  }
}

class UserPreferenceRepository {
  constructor() {
    this.preferences = new Map();
  }
  setPreferences(userId, channels) {
    this.preferences.set(userId, channels);
  }
  getPreferences(userId) {
    const channels = this.preferences.get(userId) || [ChannelType.EMAIL];
    return [...channels].sort((a, b) => CHANNEL_ORDER.indexOf(a) - CHANNEL_ORDER.indexOf(b));
  }
}

class NotificationDispatcher {
  constructor() {
    this.channels = new Map();
  }
  registerChannel(channel) {
    this.channels.set(channel.getType(), channel);
  }
  send(notification) {
    const channel = this.channels.get(notification.channelType);
    if (channel === undefined) {
      console.log(`  No channel registered for ${notification.channelType}`);
      return;
    }
    if (!channel.sendNotification(notification)) {
      console.log(`  Giving up on ${notification.channelType} for ${notification.userId}`);
    }
  }
}

class NotificationService {
  constructor(templateRepository, preferenceRepository, dispatcher) {
    this.templateRepository = templateRepository;
    this.preferenceRepository = preferenceRepository;
    this.dispatcher = dispatcher;
    this.queue = [];
    this.processedRequests = new Set();
  }

  submitNotification(request) {
    if (this.processedRequests.has(request.requestId)) {
      console.log(`Duplicate request ignored: ${request.requestId}`);
      return;
    }
    this.processedRequests.add(request.requestId);
    this.queue.push(request);
  }

  notificationProcessor() {
    while (this.queue.length > 0) {
      const request = this.queue.shift();
      console.log(`Processing ${request.requestId} from ${request.clientId}`);
      const message = this.templateRepository.render(request.templateId, request.params);
      for (const type of this.preferenceRepository.getPreferences(request.userId)) {
        this.dispatcher.send(new Notification(request.userId, message, type));
      }
    }
  }

  start() {
    this.notificationProcessor();
  }

  shutdown() {}
}

const templates = new NotificationTemplateRepository();
templates.addTemplate("WELCOME", "Welcome {name}!");
templates.addTemplate("OTP", "Your OTP is {otp}");

const preferences = new UserPreferenceRepository();
preferences.setPreferences("alice", [ChannelType.EMAIL, ChannelType.SMS]);
preferences.setPreferences("bob", [ChannelType.PUSH]);

const dispatcher = new NotificationDispatcher();
dispatcher.registerChannel(new RetryNotificationChannel(new EmailNotificationChannel(), 3));
dispatcher.registerChannel(new RetryNotificationChannel(new SMSNotificationChannel(), 3));
dispatcher.registerChannel(new RetryNotificationChannel(new PushNotificationChannel(2), 3));

const service = new NotificationService(templates, preferences, dispatcher);

service.submitNotification(new NotificationRequest("r1", "app-1", "alice", "WELCOME", { name: "Alice" }));
service.submitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP", { otp: "4821" }));
service.submitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP", { otp: "4821" }));
service.submitNotification(new NotificationRequest("r3", "app-2", "carol", "WELCOME", { name: "Carol" }));

service.start();
service.shutdown();
