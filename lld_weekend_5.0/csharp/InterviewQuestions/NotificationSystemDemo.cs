// =====================================================================
// TOPIC: Notification system (LLD interview question).
// Clients submit NotificationRequests; a worker thread pulls them from a
// queue, renders the template, looks up the user's channel preferences
// and hands each Notification to the dispatcher. Channels (Email, SMS,
// Push) are extensible, and RetryNotificationChannel is a decorator
// adding retries. Duplicate request ids are ignored.
//
// C# note: Java's BlockingQueue is BlockingCollection (CompleteAdding
// replaces the STOP sentinel); EnumSet becomes a SortedSet of the enum,
// ordered by declaration like Java; ConcurrentHashMap.newKeySet() is a
// HashSet guarded by a lock.
// =====================================================================

using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Threading;

namespace LldWeekend.NotificationSystemDemo
{
    public enum ChannelType { EMAIL, SMS, PUSH }

    public class NotificationRequest
    {
        public string RequestId;
        public string ClientId;
        public string UserId;
        public string TemplateId;
        public Dictionary<string, string> Params;

        public NotificationRequest(string requestId, string clientId, string userId, string templateId,
            Dictionary<string, string> parameters)
        {
            RequestId = requestId;
            ClientId = clientId;
            UserId = userId;
            TemplateId = templateId;
            Params = parameters;
        }
    }

    public class Notification
    {
        public string UserId;
        public string Message;
        public ChannelType ChannelType;

        public Notification(string userId, string message, ChannelType channelType)
        {
            UserId = userId;
            Message = message;
            ChannelType = channelType;
        }
    }

    public interface INotificationChannel
    {
        ChannelType GetType2();
        bool SendNotification(Notification notification);
    }

    public class EmailNotificationChannel : INotificationChannel
    {
        public ChannelType GetType2() { return ChannelType.EMAIL; }

        public bool SendNotification(Notification notification)
        {
            Console.WriteLine("  [EMAIL] to " + notification.UserId + ": " + notification.Message);
            return true;
        }
    }

    public class SMSNotificationChannel : INotificationChannel
    {
        public ChannelType GetType2() { return ChannelType.SMS; }

        public bool SendNotification(Notification notification)
        {
            Console.WriteLine("  [SMS] to " + notification.UserId + ": " + notification.Message);
            return true;
        }
    }

    // Fails the first `failures` attempts to demonstrate the retry decorator
    public class PushNotificationChannel : INotificationChannel
    {
        private int _failures;

        public PushNotificationChannel(int failures)
        {
            _failures = failures;
        }

        public ChannelType GetType2() { return ChannelType.PUSH; }

        public bool SendNotification(Notification notification)
        {
            if (_failures > 0)
            {
                _failures--;
                Console.WriteLine("  [PUSH] to " + notification.UserId + " failed");
                return false;
            }
            Console.WriteLine("  [PUSH] to " + notification.UserId + ": " + notification.Message);
            return true;
        }
    }

    // Decorator: retries the wrapped channel up to maxAttempts times
    public class RetryNotificationChannel : INotificationChannel
    {
        private readonly INotificationChannel _channel;
        private readonly int _maxAttempts;

        public RetryNotificationChannel(INotificationChannel channel, int maxAttempts)
        {
            _channel = channel;
            _maxAttempts = maxAttempts;
        }

        public ChannelType GetType2() { return _channel.GetType2(); }

        public bool SendNotification(Notification notification)
        {
            for (int attempt = 1; attempt <= _maxAttempts; attempt++)
            {
                if (_channel.SendNotification(notification))
                    return true;
                Console.WriteLine("  retry " + attempt + "/" + _maxAttempts + " for " + _channel.GetType2());
            }
            return false;
        }
    }

    public class NotificationTemplateRepository
    {
        private readonly Dictionary<string, string> _templates = new Dictionary<string, string>();

        public void AddTemplate(string templateId, string template)
        {
            _templates[templateId] = template;
        }

        public string Render(string templateId, Dictionary<string, string> parameters)
        {
            if (!_templates.TryGetValue(templateId, out var message))
                throw new ArgumentException("Unknown template: " + templateId);
            foreach (var entry in parameters)
                message = message.Replace("{" + entry.Key + "}", entry.Value);
            return message;
        }
    }

    public class UserPreferenceRepository
    {
        private readonly ConcurrentDictionary<string, SortedSet<ChannelType>> _preferences =
            new ConcurrentDictionary<string, SortedSet<ChannelType>>();

        public void SetPreferences(string userId, SortedSet<ChannelType> channels)
        {
            _preferences[userId] = channels;
        }

        public SortedSet<ChannelType> GetPreferences(string userId)
        {
            return _preferences.TryGetValue(userId, out var channels)
                ? channels
                : new SortedSet<ChannelType> { ChannelType.EMAIL };
        }
    }

    public class NotificationDispatcher
    {
        private readonly Dictionary<ChannelType, INotificationChannel> _channels =
            new Dictionary<ChannelType, INotificationChannel>();

        public void RegisterChannel(INotificationChannel channel)
        {
            _channels[channel.GetType2()] = channel;
        }

        public void Send(Notification notification)
        {
            if (!_channels.TryGetValue(notification.ChannelType, out var channel))
            {
                Console.WriteLine("  No channel registered for " + notification.ChannelType);
                return;
            }
            if (!channel.SendNotification(notification))
                Console.WriteLine("  Giving up on " + notification.ChannelType + " for " + notification.UserId);
        }
    }

    public class NotificationService
    {
        private readonly NotificationTemplateRepository _templateRepository;
        private readonly UserPreferenceRepository _preferenceRepository;
        private readonly NotificationDispatcher _dispatcher;
        private readonly BlockingCollection<NotificationRequest> _queue = new BlockingCollection<NotificationRequest>();
        private readonly HashSet<string> _processedRequests = new HashSet<string>();
        private readonly Thread _worker;

        public NotificationService(NotificationTemplateRepository templateRepository,
            UserPreferenceRepository preferenceRepository, NotificationDispatcher dispatcher)
        {
            _templateRepository = templateRepository;
            _preferenceRepository = preferenceRepository;
            _dispatcher = dispatcher;
            _worker = new Thread(NotificationProcessor);
        }

        public void Start()
        {
            _worker.Start();
        }

        public void SubmitNotification(NotificationRequest request)
        {
            lock (_processedRequests)
            {
                if (!_processedRequests.Add(request.RequestId))
                {
                    Console.WriteLine("Duplicate request ignored: " + request.RequestId);
                    return;
                }
            }
            _queue.Add(request);
        }

        public void NotificationProcessor()
        {
            foreach (var request in _queue.GetConsumingEnumerable())
            {
                Console.WriteLine("Processing " + request.RequestId + " from " + request.ClientId);
                string message = _templateRepository.Render(request.TemplateId, request.Params);
                foreach (var type in _preferenceRepository.GetPreferences(request.UserId))
                    _dispatcher.Send(new Notification(request.UserId, message, type));
            }
        }

        public void Shutdown()
        {
            _queue.CompleteAdding();
            _worker.Join();
        }
    }

    public static class Program
    {
        public static void Main()
        {
            var templates = new NotificationTemplateRepository();
            templates.AddTemplate("WELCOME", "Welcome {name}!");
            templates.AddTemplate("OTP", "Your OTP is {otp}");

            var preferences = new UserPreferenceRepository();
            preferences.SetPreferences("alice", new SortedSet<ChannelType> { ChannelType.EMAIL, ChannelType.SMS });
            preferences.SetPreferences("bob", new SortedSet<ChannelType> { ChannelType.PUSH });

            var dispatcher = new NotificationDispatcher();
            dispatcher.RegisterChannel(new RetryNotificationChannel(new EmailNotificationChannel(), 3));
            dispatcher.RegisterChannel(new RetryNotificationChannel(new SMSNotificationChannel(), 3));
            dispatcher.RegisterChannel(new RetryNotificationChannel(new PushNotificationChannel(2), 3));

            var service = new NotificationService(templates, preferences, dispatcher);

            service.SubmitNotification(new NotificationRequest("r1", "app-1", "alice", "WELCOME",
                new Dictionary<string, string> { { "name", "Alice" } }));
            service.SubmitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP",
                new Dictionary<string, string> { { "otp", "4821" } }));
            service.SubmitNotification(new NotificationRequest("r2", "app-1", "bob", "OTP",
                new Dictionary<string, string> { { "otp", "4821" } }));
            service.SubmitNotification(new NotificationRequest("r3", "app-2", "carol", "WELCOME",
                new Dictionary<string, string> { { "name", "Carol" } }));

            service.Start();
            service.Shutdown();
        }
    }
}
