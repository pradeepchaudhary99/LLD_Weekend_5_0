// =====================================================================
// TOPIC: Decorator pattern.
// Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
// editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT a
// subclass explosion. Decorators implement the SAME interface as what
// they wrap, so they can be stacked in any order.
// =====================================================================

using System;

namespace LldWeekend.DecoratorDesignPatternDemo
{
    public interface IPayment
    {
        void MakePayment(int amount);
    }

    public class CardPayment : IPayment
    {
        public void MakePayment(int amount) =>
            Console.WriteLine($"Card Payment of {amount} (100 lines of code running)");
    }

    public class UPIPayment : IPayment
    {
        public void MakePayment(int amount) =>
            Console.WriteLine($"UPI Payment of {amount} (100 lines of code running)");
    }

    // Tiny fixed-quota limiter so the decorator does real work.
    public class RateLimiter
    {
        private readonly int _maxCalls;
        private int _calls;

        public RateLimiter(int maxCalls) => _maxCalls = maxCalls;

        public bool TryAcquire()
        {
            if (_calls >= _maxCalls) return false;
            _calls++;
            return true;
        }
    }

    // IS-A IPayment (can be wrapped again) and HAS-A IPayment (wrapped).
    public abstract class PaymentDecorator : IPayment
    {
        protected readonly IPayment Wrapped;

        protected PaymentDecorator(IPayment wrapped) => Wrapped = wrapped;

        public abstract void MakePayment(int amount);
    }

    public class RateLimiterDecorator : PaymentDecorator
    {
        private readonly RateLimiter _rateLimiter = new RateLimiter(2);

        public RateLimiterDecorator(IPayment wrapped) : base(wrapped) { }

        public override void MakePayment(int amount)
        {
            if (!_rateLimiter.TryAcquire())
            {
                Console.WriteLine($"Rate limit exceeded, payment of {amount} rejected");
                return;
            }
            Console.WriteLine("Rate limiting check passed");
            Wrapped.MakePayment(amount); // delegate
        }
    }

    public class LBDecorator : PaymentDecorator
    {
        public LBDecorator(IPayment wrapped) : base(wrapped) { }

        public override void MakePayment(int amount)
        {
            Console.WriteLine("Load balancing: routing request to a healthy node");
            Wrapped.MakePayment(amount);
        }
    }

    public static class Program
    {
        public static void Main()
        {
            // Reads inside-out: UPI, wrapped by rate limiter, wrapped by LB.
            IPayment payment = new LBDecorator(new RateLimiterDecorator(new UPIPayment()));
            payment.MakePayment(1000);
            payment.MakePayment(2000);
            payment.MakePayment(3000); // quota (2) exhausted -> rejected
        }
    }
}
