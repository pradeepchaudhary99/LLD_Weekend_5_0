// =====================================================================
// TOPIC: Factory Method pattern, shown two ways on the same
// Notification products: (1) a simple factory object selected at
// runtime (INotificationFactory), and (2) the classic subclass-driven
// factory method (NotificationCreator), where each subclass decides
// which product to create.
// =====================================================================

using System;

namespace LldWeekend.FactoryMethodDemo
{
    public interface INotification
    {
        void Send(string message);
    }

    public class EmailNotification : INotification
    {
        public void Send(string message) => Console.WriteLine($"Email: {message}");
    }

    public class SMSNotification : INotification
    {
        public void Send(string message) => Console.WriteLine($"SMS: {message}");
    }

    public class WhatsappNotification : INotification
    {
        public void Send(string message) => Console.WriteLine($"Whatsapp: {message}");
    }

    public interface INotificationFactory
    {
        INotification GetNotification();
    }

    public class EmailNotificationFactory : INotificationFactory
    {
        public INotification GetNotification() => new EmailNotification();
    }

    public class SMSNotificationFactory : INotificationFactory
    {
        public INotification GetNotification() => new SMSNotification();
    }

    public class WhatsappNotificationFactory : INotificationFactory
    {
        public INotification GetNotification() => new WhatsappNotification();
    }

    public class NotificationService
    {
        private INotificationFactory _factory;

        public void SetFactory(INotificationFactory factory) => _factory = factory;

        public void SendNotification(string message) => _factory.GetNotification().Send(message);
    }

    // Classic Factory Method: each concrete creator decides what to build.
    public abstract class NotificationCreator
    {
        public abstract INotification CreateNotification();

        public void NotifyUser(string message) => CreateNotification().Send(message);
    }

    public class EmailNotificationCreator : NotificationCreator
    {
        public override INotification CreateNotification() => new EmailNotification();
    }

    public class SMSNotificationCreator : NotificationCreator
    {
        public override INotification CreateNotification() => new SMSNotification();
    }

    public static class FactoryMethodDemoProgram
    {
        public static void Main()
        {
            var service = new NotificationService();

            service.SetFactory(new EmailNotificationFactory());
            service.SendNotification("Hello Pradeep!");

            service.SetFactory(new SMSNotificationFactory());
            service.SendNotification("Your OTP is 1234");

            service.SetFactory(new WhatsappNotificationFactory());
            service.SendNotification("You have a new message");

            // Factory Method (subclass-driven) variant, same products:
            NotificationCreator creator = new EmailNotificationCreator();
            creator.NotifyUser("Hello Pradeep!");

            creator = new SMSNotificationCreator();
            creator.NotifyUser("Your OTP is 1234");
        }
    }
}
