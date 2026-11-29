import java.util.ArrayList;
import java.util.List;

// =====================================================================
// TOPIC: Observer pattern (publish/subscribe).
// A subject (YoutubeChannel) keeps a list of observers and notifies them
// all when something happens. The channel only knows the
// YoutubeObserver interface, so new subscriber types can be added
// without changing the channel (Open/Closed, loose coupling).
// =====================================================================

interface YoutubeObserver {
    void notifyMe(String videoName);
}

class Pradeep implements YoutubeObserver {
    @Override
    public void notifyMe(String videoName) {
        System.out.println("Pradeep Got message from youtube Video uploaded: " + videoName);
    }
}

class Shiv implements YoutubeObserver {
    @Override
    public void notifyMe(String videoName) {
        System.out.println("Shiv Got message from youtube Video uploaded: " + videoName);
    }
}

interface YoutubeObservable {
    void subscribe(YoutubeObserver observer);
    void unsubscribe(YoutubeObserver observer);
}

class YoutubeChannel implements YoutubeObservable {

    private final List<YoutubeObserver> observers = new ArrayList<>();

    @Override
    public void subscribe(YoutubeObserver observer) {
        observers.add(observer);
    }

    @Override
    public void unsubscribe(YoutubeObserver observer) {
        observers.remove(observer);
    }

    private void triggerNotify(String videoName) {
        for (YoutubeObserver observer : observers) {
            observer.notifyMe(videoName);
        }
    }

    void uploadVideo(String name) {
        triggerNotify(name);
    }
}

public class ObserverDesignPattern {
    public static void main(String[] args) {
        Pradeep pradeep = new Pradeep();
        Shiv shiv = new Shiv();

        YoutubeChannel channel = new YoutubeChannel();
        channel.subscribe(pradeep);
        channel.subscribe(shiv);

        channel.uploadVideo("LLD Roadmap");

        // Unsubscribed observers stop receiving updates.
        channel.unsubscribe(shiv);
        channel.uploadVideo("Observer Pattern");
    }
}
