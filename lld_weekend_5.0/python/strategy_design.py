"""
TOPIC: Strategy pattern.
Encapsulate interchangeable algorithms (UPI, Card) behind one interface and
let the context (Amazon) pick one at runtime. Replaces if/else chains on
payment type and follows Open/Closed: a new payment method = a new class.

Python note: functions are first-class, so a strategy could simply be a
function. We keep classes to mirror the pattern's structure.
"""

from abc import ABC, abstractmethod
from typing import Optional


class PaymentStrategy(ABC):
    @abstractmethod
    def pay(self, amount: int) -> None: ...


class UPI(PaymentStrategy):
    def pay(self, amount: int) -> None:
        print(f"UPI payment of {amount}")


class Card(PaymentStrategy):
    def pay(self, amount: int) -> None:
        print(f"Card payment of {amount}")


class Amazon:
    """The context: HAS-A strategy and delegates to it."""

    def __init__(self) -> None:
        self._strategy: Optional[PaymentStrategy] = None

    def set_strategy(self, strategy: PaymentStrategy) -> None:
        self._strategy = strategy

    def pay_order_amount(self, amount: int) -> None:
        if self._strategy is None:  # guard: avoids AttributeError on None
            raise RuntimeError("Choose a payment strategy first")
        self._strategy.pay(amount)


def main() -> None:
    amazon = Amazon()
    amazon.set_strategy(Card())
    amazon.pay_order_amount(213)

    # Swap the algorithm at runtime.
    amazon.set_strategy(UPI())
    amazon.pay_order_amount(500)


if __name__ == "__main__":
    main()
