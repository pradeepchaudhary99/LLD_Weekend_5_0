"""
TOPIC: Factory Method pattern, shown two ways on the same Notification
products: (1) a simple factory object selected at runtime
(NotificationFactory), and (2) the classic subclass-driven factory
method (NotificationCreator), where each subclass decides which
product to create.
"""

from abc import ABC, abstractmethod


class Notification(ABC):
    @abstractmethod
    def send(self, message: str) -> None: ...


class EmailNotification(Notification):
    def send(self, message: str) -> None:
        print(f"Email: {message}")


class SMSNotification(Notification):
    def send(self, message: str) -> None:
        print(f"SMS: {message}")


class WhatsappNotification(Notification):
    def send(self, message: str) -> None:
        print(f"Whatsapp: {message}")


class NotificationFactory(ABC):
    @abstractmethod
    def get_notification(self) -> Notification: ...


class EmailNotificationFactory(NotificationFactory):
    def get_notification(self) -> Notification:
        return EmailNotification()


class SMSNotificationFactory(NotificationFactory):
    def get_notification(self) -> Notification:
        return SMSNotification()


class WhatsappNotificationFactory(NotificationFactory):
    def get_notification(self) -> Notification:
        return WhatsappNotification()


class NotificationService:
    def __init__(self) -> None:
        self.factory: NotificationFactory | None = None

    def set_factory(self, factory: NotificationFactory) -> None:
        self.factory = factory

    def send_notification(self, message: str) -> None:
        self.factory.get_notification().send(message)


# Classic Factory Method: each concrete creator decides what to build.
class NotificationCreator(ABC):
    @abstractmethod
    def create_notification(self) -> Notification: ...

    def notify_user(self, message: str) -> None:
        self.create_notification().send(message)


class EmailNotificationCreator(NotificationCreator):
    def create_notification(self) -> Notification:
        return EmailNotification()


class SMSNotificationCreator(NotificationCreator):
    def create_notification(self) -> Notification:
        return SMSNotification()


def main() -> None:
    service = NotificationService()

    service.set_factory(EmailNotificationFactory())
    service.send_notification("Hello Pradeep!")

    service.set_factory(SMSNotificationFactory())
    service.send_notification("Your OTP is 1234")

    service.set_factory(WhatsappNotificationFactory())
    service.send_notification("You have a new message")

    # Factory Method (subclass-driven) variant, same products:
    creator: NotificationCreator = EmailNotificationCreator()
    creator.notify_user("Hello Pradeep!")

    creator = SMSNotificationCreator()
    creator.notify_user("Your OTP is 1234")


if __name__ == "__main__":
    main()
