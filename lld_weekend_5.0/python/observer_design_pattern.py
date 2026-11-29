"""
TOPIC: Observer pattern (publish/subscribe).
A subject (YoutubeChannel) keeps a list of observers and notifies them all
when something happens. It only knows the YoutubeObserver interface, so new
subscriber types need no change to the channel (Open/Closed, loose coupling).

Python note: Java's two interfaces become ABCs. Since Python is duck-typed,
a plain callable would also work as an observer; ABCs keep the teaching
structure explicit.
"""

from abc import ABC, abstractmethod


class YoutubeObserver(ABC):
    @abstractmethod
    def notify_me(self, video_name: str) -> None: ...


class Pradeep(YoutubeObserver):
    def notify_me(self, video_name: str) -> None:
        print(f"Pradeep Got message from youtube Video uploaded: {video_name}")


class Shiv(YoutubeObserver):
    def notify_me(self, video_name: str) -> None:
        print(f"Shiv Got message from youtube Video uploaded: {video_name}")


class YoutubeObservable(ABC):
    @abstractmethod
    def subscribe(self, observer: YoutubeObserver) -> None: ...

    @abstractmethod
    def unsubscribe(self, observer: YoutubeObserver) -> None: ...


class YoutubeChannel(YoutubeObservable):
    def __init__(self) -> None:
        self._observers: list[YoutubeObserver] = []

    def subscribe(self, observer: YoutubeObserver) -> None:
        self._observers.append(observer)

    def unsubscribe(self, observer: YoutubeObserver) -> None:
        if observer in self._observers:
            self._observers.remove(observer)

    def _trigger_notify(self, video_name: str) -> None:
        for observer in self._observers:
            observer.notify_me(video_name)

    def upload_video(self, name: str) -> None:
        self._trigger_notify(name)


def main() -> None:
    pradeep = Pradeep()
    shiv = Shiv()

    channel = YoutubeChannel()
    channel.subscribe(pradeep)
    channel.subscribe(shiv)
    channel.upload_video("LLD Roadmap")

    # Unsubscribed observers stop receiving updates.
    channel.unsubscribe(shiv)
    channel.upload_video("Observer Pattern")


if __name__ == "__main__":
    main()
