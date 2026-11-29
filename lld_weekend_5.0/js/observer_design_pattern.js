// =====================================================================
// TOPIC: Observer pattern (publish/subscribe).
// A subject (YoutubeChannel) keeps a list of observers and notifies them
// all when something happens. It only relies on observers having a
// notifyMe(videoName) method, so new subscriber types need no change to
// the channel (Open/Closed, loose coupling).
//
// JS note: no interfaces -> the YoutubeObserver / YoutubeObservable
// contracts are implicit (duck typing). Node also ships EventEmitter,
// which is this same pattern built in.
// =====================================================================

"use strict";

class Pradeep {
  notifyMe(videoName) {
    console.log(`Pradeep Got message from youtube Video uploaded: ${videoName}`);
  }
}

class Shiv {
  notifyMe(videoName) {
    console.log(`Shiv Got message from youtube Video uploaded: ${videoName}`);
  }
}

class YoutubeChannel {
  #observers = [];

  subscribe(observer) {
    this.#observers.push(observer);
  }

  unsubscribe(observer) {
    const i = this.#observers.indexOf(observer);
    if (i !== -1) this.#observers.splice(i, 1);
  }

  #triggerNotify(videoName) {
    for (const observer of this.#observers) {
      observer.notifyMe(videoName);
    }
  }

  uploadVideo(name) {
    this.#triggerNotify(name);
  }
}

const pradeep = new Pradeep();
const shiv = new Shiv();

const channel = new YoutubeChannel();
channel.subscribe(pradeep);
channel.subscribe(shiv);
channel.uploadVideo("LLD Roadmap");

// Unsubscribed observers stop receiving updates.
channel.unsubscribe(shiv);
channel.uploadVideo("Observer Pattern");
