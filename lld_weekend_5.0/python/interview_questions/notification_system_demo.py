"""
TOPIC: Notification system (LLD interview question).
Clients submit NotificationRequests; a worker thread pulls them from a
queue, renders the template, looks up the user's channel preferences and
hands each Notification to the dispatcher. Channels (Email, SMS, Push) are
extensible, and a RetryNotificationChannel decorator adds retry logic.
Duplicate request ids are ignored.

Python note: Java's BlockingQueue is queue.Queue; EnumSet iteration order
(declaration order) is kept by sorting on the enum's definition order.
"""

import queue
import threading
from abc import ABC, abstractmethod
from enum import Enum
from typing import Dict, List, Optional, Set


class ChannelType(Enum):
    EMAIL = 0
    SMS = 1
    PUSH = 2


class NotificationRequest:
    def __init__(self, request_id: str, client_id: str, user_id: str,
                 template_id: str, params: Dict[str, str]) -> None:
        self.request_id = request_id
        self.client_id = client_id
        self.user_id = user_id
        self.template_id = template_id
        self.params = params


class Notification:
    def __init__(self, user_id: str, message: str, channel_type: ChannelType) -> None:
        self.user_id = user_id
        self.message = message
        self.channel_type = channel_type


class NotificationChannel(ABC):
    @abstractmethod
    def get_type(self) -> ChannelType:
        pass

    @abstractmethod
    def send_notification(self, notification: Notification) -> bool:
        pass


class EmailNotificationChannel(NotificationChannel):
    def get_type(self) -> ChannelType:
        return ChannelType.EMAIL

    def send_notification(self, notification: Notification) -> bool:
        print(f"  [EMAIL] to {notification.user_id}: {notification.message}")
        return True


class SMSNotificationChannel(NotificationChannel):
    def get_type(self) -> ChannelType:
        return ChannelType.SMS

    def send_notification(self, notification: Notification) -> bool:
        print(f"  [SMS] to {notification.user_id}: {notification.message}")
        return True


# Fails the first `failures` attempts to demonstrate the retry decorator
class PushNotificationChannel(NotificationChannel):
    def __init__(self, failures: int) -> None:
        self._failures = failures

    def get_type(self) -> ChannelType:
        return ChannelType.PUSH

    def send_notification(self, notification: Notification) -> bool:
        if self._failures > 0:
            self._failures -= 1
            print(f"  [PUSH] to {notification.user_id} failed")
            return False
        print(f"  [PUSH] to {notification.user_id}: {notification.message}")
        return True


# Decorator: retries the wrapped channel up to max_attempts times
class RetryNotificationChannel(NotificationChannel):
    def __init__(self, channel: NotificationChannel, max_attempts: int) -> None:
        self._channel = channel
        self._max_attempts = max_attempts

    def get_type(self) -> ChannelType:
        return self._channel.get_type()

    def send_notification(self, notification: Notification) -> bool:
        for attempt in range(1, self._max_attempts + 1):
            if self._channel.send_notification(notification):
                return True
            print(f"  retry {attempt}/{self._max_attempts} for {self._channel.get_type().name}")
        return False


class NotificationTemplateRepository:
    def __init__(self) -> None:
        self._templates: Dict[str, str] = {}

    def add_template(self, template_id: str, template: str) -> None:
        self._templates[template_id] = template

    def render(self, template_id: str, params: Dict[str, str]) -> str:
        message = self._templates.get(template_id)
        if message is None:
            raise ValueError(f"Unknown template: {template_id}")
        for key, value in params.items():
            message = message.replace("{" + key + "}", value)
        return message


class UserPreferenceRepository:
    def __init__(self) -> None:
        self._preferences: Dict[str, Set[ChannelType]] = {}

    def set_preferences(self, user_id: str, channels: Set[ChannelType]) -> None:
        self._preferences[user_id] = channels

    def get_preferences(self, user_id: str) -> List[ChannelType]:
        channels = self._preferences.get(user_id, {ChannelType.EMAIL})
        return sorted(channels, key=lambda c: c.value)


class NotificationDispatcher:
    def __init__(self) -> None:
        self._channels: Dict[ChannelType, NotificationChannel] = {}

    def register_channel(self, channel: NotificationChannel) -> None:
        self._channels[channel.get_type()] = channel

    def send(self, notification: Notification) -> None:
        channel = self._channels.get(notification.channel_type)
        if channel is None:
            print(f"  No channel registered for {notification.channel_type.name}")
            return
        if not channel.send_notification(notification):
            print(f"  Giving up on {notification.channel_type.name} for {notification.user_id}")


class NotificationService:
    def __init__(self, template_repository: NotificationTemplateRepository,
                 preference_repository: UserPreferenceRepository,
                 dispatcher: NotificationDispatcher) -> None:
        self._template_repository = template_repository
        self._preference_repository = preference_repository
        self._dispatcher = dispatcher
        self._queue: "queue.Queue[Optional[NotificationRequest]]" = queue.Queue()
        self._processed_requests: Set[str] = set()
        self._lock = threading.Lock()
        self._worker = threading.Thread(target=self.notification_processor)

    def start(self) -> None:
        self._worker.start()

    def submit_notification(self, request: NotificationRequest) -> None:
        with self._lock:
            if request.request_id in self._processed_requests:
                print(f"Duplicate request ignored: {request.request_id}")
                return
            self._processed_requests.add(request.request_id)
        self._queue.put(request)

    def notification_processor(self) -> None:
        while True:
            request = self._queue.get()
            if request is None:
                return
            print(f"Processing {request.request_id} from {request.client_id}")
            message = self._template_repository.render(request.template_id, request.params)
            for channel_type in self._preference_repository.get_preferences(request.user_id):
                self._dispatcher.send(Notification(request.user_id, message, channel_type))

    def shutdown(self) -> None:
        self._queue.put(None)
        self._worker.join()


def main() -> None:
    templates = NotificationTemplateRepository()
    templates.add_template("WELCOME", "Welcome {name}!")
    templates.add_template("OTP", "Your OTP is {otp}")

    preferences = UserPreferenceRepository()
    preferences.set_preferences("alice", {ChannelType.EMAIL, ChannelType.SMS})
    preferences.set_preferences("bob", {ChannelType.PUSH})

    dispatcher = NotificationDispatcher()
    dispatcher.register_channel(RetryNotificationChannel(EmailNotificationChannel(), 3))
    dispatcher.register_channel(RetryNotificationChannel(SMSNotificationChannel(), 3))
    dispatcher.register_channel(RetryNotificationChannel(PushNotificationChannel(2), 3))

    service = NotificationService(templates, preferences, dispatcher)

    service.submit_notification(NotificationRequest("r1", "app-1", "alice", "WELCOME", {"name": "Alice"}))
    service.submit_notification(NotificationRequest("r2", "app-1", "bob", "OTP", {"otp": "4821"}))
    service.submit_notification(NotificationRequest("r2", "app-1", "bob", "OTP", {"otp": "4821"}))
    service.submit_notification(NotificationRequest("r3", "app-2", "carol", "WELCOME", {"name": "Carol"}))

    service.start()
    service.shutdown()


if __name__ == "__main__":
    main()
