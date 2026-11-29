// =====================================================================
// TOPIC: Observer pattern (publish/subscribe).
// A subject (YoutubeChannel) keeps a list of observers and notifies them
// all when something happens. It only knows the IYoutubeObserver
// interface, so new subscriber types need no change to the channel
// (Open/Closed, loose coupling).
//
// C# note: the language has built-in events/delegates (and
// IObservable<T>) that implement this pattern; we use explicit
// interfaces here to mirror the classic structure.
// =====================================================================

using System;
using System.Collections.Generic;

namespace LldWeekend.ObserverDesignPattern
{
    public interface IYoutubeObserver
    {
        void NotifyMe(string videoName);
    }

    public class Pradeep : IYoutubeObserver
    {
        public void NotifyMe(string videoName) =>
            Console.WriteLine($"Pradeep Got message from youtube Video uploaded: {videoName}");
    }

    public class Shiv : IYoutubeObserver
    {
        public void NotifyMe(string videoName) =>
            Console.WriteLine($"Shiv Got message from youtube Video uploaded: {videoName}");
    }

    public interface IYoutubeObservable
    {
        void Subscribe(IYoutubeObserver observer);
        void Unsubscribe(IYoutubeObserver observer);
    }

    public class YoutubeChannel : IYoutubeObservable
    {
        private readonly List<IYoutubeObserver> _observers = new List<IYoutubeObserver>();

        public void Subscribe(IYoutubeObserver observer) => _observers.Add(observer);

        public void Unsubscribe(IYoutubeObserver observer) => _observers.Remove(observer);

        private void TriggerNotify(string videoName)
        {
            foreach (var observer in _observers)
            {
                observer.NotifyMe(videoName);
            }
        }

        public void UploadVideo(string name) => TriggerNotify(name);
    }

    public static class Program
    {
        public static void Main()
        {
            var pradeep = new Pradeep();
            var shiv = new Shiv();

            var channel = new YoutubeChannel();
            channel.Subscribe(pradeep);
            channel.Subscribe(shiv);
            channel.UploadVideo("LLD Roadmap");

            // Unsubscribed observers stop receiving updates.
            channel.Unsubscribe(shiv);
            channel.UploadVideo("Observer Pattern");
        }
    }
}
