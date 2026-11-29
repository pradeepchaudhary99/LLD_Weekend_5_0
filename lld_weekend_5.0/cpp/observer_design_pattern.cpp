// =====================================================================
// TOPIC: Observer pattern (publish/subscribe).
// A subject (YoutubeChannel) keeps a list of observers and notifies them
// all when something happens. It only knows the YoutubeObserver
// interface, so new subscriber types need no change to the channel
// (Open/Closed, loose coupling).
//
// C++ note: the channel stores NON-OWNING raw pointers (observers outlive
// the channel here and own themselves). Unsubscribe uses the
// erase-remove idiom. In production, weak_ptr avoids dangling observers.
// =====================================================================

#include <algorithm>
#include <iostream>
#include <string>
#include <vector>

class YoutubeObserver {
public:
    virtual ~YoutubeObserver() = default;
    virtual void notifyMe(const std::string& videoName) = 0;
};

class Pradeep : public YoutubeObserver {
public:
    void notifyMe(const std::string& videoName) override {
        std::cout << "Pradeep Got message from youtube Video uploaded: " << videoName << "\n";
    }
};

class Shiv : public YoutubeObserver {
public:
    void notifyMe(const std::string& videoName) override {
        std::cout << "Shiv Got message from youtube Video uploaded: " << videoName << "\n";
    }
};

class YoutubeObservable {
public:
    virtual ~YoutubeObservable() = default;
    virtual void subscribe(YoutubeObserver* observer) = 0;
    virtual void unsubscribe(YoutubeObserver* observer) = 0;
};

class YoutubeChannel : public YoutubeObservable {
    std::vector<YoutubeObserver*> observers_;

    void triggerNotify(const std::string& videoName) {
        for (auto* observer : observers_) observer->notifyMe(videoName);
    }

public:
    void subscribe(YoutubeObserver* observer) override {
        observers_.push_back(observer);
    }
    void unsubscribe(YoutubeObserver* observer) override {
        observers_.erase(std::remove(observers_.begin(), observers_.end(), observer),
                         observers_.end());
    }
    void uploadVideo(const std::string& name) { triggerNotify(name); }
};

int main() {
    Pradeep pradeep;
    Shiv shiv;

    YoutubeChannel channel;
    channel.subscribe(&pradeep);
    channel.subscribe(&shiv);
    channel.uploadVideo("LLD Roadmap");

    // Unsubscribed observers stop receiving updates.
    channel.unsubscribe(&shiv);
    channel.uploadVideo("Observer Pattern");
    return 0;
}
