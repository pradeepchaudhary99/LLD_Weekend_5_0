// =====================================================================
// TOPIC: Observer pattern (publish/subscribe).
// A subject (YoutubeChannel) keeps a list of observers and notifies them
// all when something happens. It only knows the YoutubeObserver
// interface, so new subscriber types need no change to the channel
// (Open/Closed, loose coupling).
//
// Go note: interfaces are implicit, and unsubscribe compares interface
// values, which works here because observers are pointers (comparable).
// =====================================================================

package main

import "fmt"

type YoutubeObserver interface {
	NotifyMe(videoName string)
}

type Pradeep struct{}

func (*Pradeep) NotifyMe(videoName string) {
	fmt.Println("Pradeep Got message from youtube Video uploaded:", videoName)
}

type Shiv struct{}

func (*Shiv) NotifyMe(videoName string) {
	fmt.Println("Shiv Got message from youtube Video uploaded:", videoName)
}

type YoutubeObservable interface {
	Subscribe(o YoutubeObserver)
	Unsubscribe(o YoutubeObserver)
}

type YoutubeChannel struct {
	observers []YoutubeObserver
}

func (c *YoutubeChannel) Subscribe(o YoutubeObserver) {
	c.observers = append(c.observers, o)
}

func (c *YoutubeChannel) Unsubscribe(o YoutubeObserver) {
	for i, obs := range c.observers {
		if obs == o {
			c.observers = append(c.observers[:i], c.observers[i+1:]...)
			return
		}
	}
}

func (c *YoutubeChannel) triggerNotify(videoName string) {
	for _, o := range c.observers {
		o.NotifyMe(videoName)
	}
}

func (c *YoutubeChannel) UploadVideo(name string) {
	c.triggerNotify(name)
}

func main() {
	pradeep := &Pradeep{}
	shiv := &Shiv{}

	// Compile-time check that the channel satisfies the interface.
	var _ YoutubeObservable = (*YoutubeChannel)(nil)

	channel := &YoutubeChannel{}
	channel.Subscribe(pradeep)
	channel.Subscribe(shiv)
	channel.UploadVideo("LLD Roadmap")

	// Unsubscribed observers stop receiving updates.
	channel.Unsubscribe(shiv)
	channel.UploadVideo("Observer Pattern")
}
