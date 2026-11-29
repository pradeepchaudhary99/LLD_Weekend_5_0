"""
TOPIC: Decorator pattern.
Add behaviour (rate limiting, load balancing) around a Payment WITHOUT
editing CardPayment / UPIPayment (Open/Closed Principle) and WITHOUT a
subclass explosion. Decorators implement the SAME interface as what they
wrap, so they can be stacked in any order.

Python note: Python also has a built-in *function* decorator syntax
(@something). That is a related idea but a different feature; here we use
the classic GoF object-wrapping form.
"""

from abc import ABC, abstractmethod


class Payment(ABC):
    @abstractmethod
    def make_payment(self, amount: int) -> None: ...


class CardPayment(Payment):
    def make_payment(self, amount: int) -> None:
        print(f"Card Payment of {amount} (100 lines of code running)")


class UPIPayment(Payment):
    def make_payment(self, amount: int) -> None:
        print(f"UPI Payment of {amount} (100 lines of code running)")


class RateLimiter:
    """Tiny fixed-quota limiter so the decorator does real work."""

    def __init__(self, max_calls: int) -> None:
        self._max_calls = max_calls
        self._calls = 0

    def try_acquire(self) -> bool:
        if self._calls >= self._max_calls:
            return False
        self._calls += 1
        return True


class PaymentDecorator(Payment, ABC):
    """IS-A Payment (can be wrapped again) and HAS-A Payment (wrapped)."""

    def __init__(self, wrapped: Payment) -> None:
        self._wrapped = wrapped


class RateLimiterDecorator(PaymentDecorator):
    def __init__(self, wrapped: Payment) -> None:
        super().__init__(wrapped)
        self._rate_limiter = RateLimiter(2)

    def make_payment(self, amount: int) -> None:
        if not self._rate_limiter.try_acquire():
            print(f"Rate limit exceeded, payment of {amount} rejected")
            return
        print("Rate limiting check passed")
        self._wrapped.make_payment(amount)  # delegate


class LBDecorator(PaymentDecorator):
    def make_payment(self, amount: int) -> None:
        print("Load balancing: routing request to a healthy node")
        self._wrapped.make_payment(amount)


def main() -> None:
    # Reads inside-out: UPI, wrapped by rate limiter, wrapped by LB.
    payment: Payment = LBDecorator(RateLimiterDecorator(UPIPayment()))
    payment.make_payment(1000)
    payment.make_payment(2000)
    payment.make_payment(3000)  # quota (2) exhausted -> rejected


if __name__ == "__main__":
    main()
