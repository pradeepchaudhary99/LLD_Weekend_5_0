// =====================================================================
// TOPIC: Strategy pattern.
// Encapsulate interchangeable algorithms (UPI, Card) behind one
// interface and let the context (Amazon) pick one at runtime. Replaces
// if/else chains on payment type and follows Open/Closed: a new payment
// method = a new class, no change to Amazon.
//
// C# note: a delegate (Action<int>) could also serve as a strategy.
// =====================================================================

using System;

namespace LldWeekend.StrategyDesign
{
    public interface IPaymentStrategy
    {
        void Pay(int amount);
    }

    public class UPI : IPaymentStrategy
    {
        public void Pay(int amount) => Console.WriteLine($"UPI payment of {amount}");
    }

    public class Card : IPaymentStrategy
    {
        public void Pay(int amount) => Console.WriteLine($"Card payment of {amount}");
    }

    // The context: HAS-A strategy and delegates to it.
    public class Amazon
    {
        private IPaymentStrategy _strategy;

        public void SetStrategy(IPaymentStrategy strategy) => _strategy = strategy;

        public void PayOrderAmount(int amount)
        {
            // Guard: avoids NullReferenceException before a strategy is chosen.
            if (_strategy == null)
                throw new InvalidOperationException("Choose a payment strategy first");
            _strategy.Pay(amount);
        }
    }

    public static class Program
    {
        public static void Main()
        {
            var amazon = new Amazon();
            amazon.SetStrategy(new Card());
            amazon.PayOrderAmount(213);

            // Swap the algorithm at runtime.
            amazon.SetStrategy(new UPI());
            amazon.PayOrderAmount(500);
        }
    }
}
