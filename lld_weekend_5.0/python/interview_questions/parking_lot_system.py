"""
TOPIC: Parking lot system (LLD interview question).
Multi-floor lot with typed spots, entry/exit gates, tickets, and pluggable
ParkingStrategy / PricingStrategy (Strategy pattern). Spot assignment is
guarded by a lock for thread safety.

Python note: Enum replaces Java enums; a dict keyed by SpotType replaces
EnumMap. Names keep the original spelling (Vechicle, ParkingStratetgy).
"""

import math
import time
from abc import ABC, abstractmethod
from enum import Enum
from threading import RLock
from typing import Dict, List, Optional


class VechicleType(Enum):
    BIKE = "BIKE"
    CAR = "CAR"
    TRUCK = "TRUCK"


class Vechicle:
    def __init__(self, registration_number: str, type: VechicleType) -> None:
        self.registration_number = registration_number
        self.type = type


class SpotType(Enum):
    SMALL = "SMALL"
    MEDIUM = "MEDIUM"
    LARGE = "LARGE"


class ParkingSpot:
    def __init__(self, id: str, type: SpotType) -> None:
        self.id = id
        self.type = type
        self.is_free = True
        self.vechicle: Optional[Vechicle] = None
        self._lock = RLock()

    def park(self, vechicle: Vechicle) -> bool:
        with self._lock:
            if not self.is_free or not self.can_fit(vechicle):
                return False
            self.vechicle = vechicle
            self.is_free = False
            return True

    def unpark(self) -> None:
        with self._lock:
            self.vechicle = None
            self.is_free = True

    def is_available(self) -> bool:
        with self._lock:
            return self.is_free

    def can_fit(self, vechicle: Vechicle) -> bool:
        if vechicle.type == VechicleType.BIKE:
            return True
        if vechicle.type == VechicleType.CAR:
            return self.type != SpotType.SMALL
        return self.type == SpotType.LARGE


class ParkingFloor:
    def __init__(self, id: str) -> None:
        self.id = id
        self.spots: List[ParkingSpot] = []

    def get_available_spots(self) -> List[ParkingSpot]:
        return [s for s in self.spots if s.is_available()]

    def get_availability(self) -> Dict[SpotType, int]:
        availability = {t: 0 for t in SpotType}
        for spot in self.get_available_spots():
            availability[spot.type] += 1
        return availability


class TicketStatus(Enum):
    ACTIVE = "ACTIVE"
    PAYMENT_PENDING = "PAYMENT_PENDING"
    CLOSED = "CLOSED"


class ParkingTicket:
    def __init__(self, id: str, vechicle: Vechicle, spot: ParkingSpot, entry_time: float) -> None:
        self.id = id
        self.vechicle = vechicle
        self.spot = spot
        self.entry_time = entry_time  # seconds
        self.status = TicketStatus.ACTIVE
        self.parking_fee = 0.0


class ParkingStratetgy(ABC):
    @abstractmethod
    def get_slot(self, floors: List[ParkingFloor], vechicle: Vechicle) -> Optional[ParkingSpot]: ...


class FirstAvailableStratetgy(ParkingStratetgy):
    def get_slot(self, floors: List[ParkingFloor], vechicle: Vechicle) -> Optional[ParkingSpot]:
        for floor in floors:
            for spot in floor.get_available_spots():
                if spot.can_fit(vechicle):
                    return spot
        return None


class PricingStrategy(ABC):
    @abstractmethod
    def calculate_fee(self, ticket: ParkingTicket, exit_time: float) -> float: ...


class HourlyPricingStrategy(PricingStrategy):
    RATES = {SpotType.SMALL: 10.0, SpotType.MEDIUM: 20.0, SpotType.LARGE: 40.0}

    def calculate_fee(self, ticket: ParkingTicket, exit_time: float) -> float:
        hours = max(1, math.ceil((exit_time - ticket.entry_time) / 3600))
        return hours * self.RATES[ticket.spot.type]


class PaymentService:
    def pay(self, ticket: ParkingTicket, amount: float) -> bool:
        print(f"Payment of {amount} received for ticket {ticket.id}")
        return True


class ParkingLot:
    def __init__(self, id: str, parking_stratetgy: ParkingStratetgy,
                 pricing_strategy: PricingStrategy, payment_service: PaymentService) -> None:
        self.id = id
        self.floors: List[ParkingFloor] = []
        self.entry_gates: List["EntryGate"] = []
        self.exit_gates: List["ExitGate"] = []
        self.active_tickets: Dict[str, ParkingTicket] = {}
        self.parking_stratetgy = parking_stratetgy
        self.pricing_strategy = pricing_strategy
        self.payment_service = payment_service
        self._ticket_counter = 0
        self._lock = RLock()

    def park_vechicle(self, vechicle: Vechicle) -> ParkingTicket:
        with self._lock:
            spot = self.parking_stratetgy.get_slot(self.floors, vechicle)
            if spot is None or not spot.park(vechicle):
                raise RuntimeError(f"No parking spot available for {vechicle.registration_number}")
            self._ticket_counter += 1
            ticket = ParkingTicket(f"T{self._ticket_counter}", vechicle, spot, time.time())
            self.active_tickets[ticket.id] = ticket
            return ticket

    def unpark_vechicle(self, ticket: ParkingTicket, exit_time: float) -> float:
        with self._lock:
            ticket.parking_fee = self.pricing_strategy.calculate_fee(ticket, exit_time)
            ticket.status = TicketStatus.PAYMENT_PENDING
            self.payment_service.pay(ticket, ticket.parking_fee)
            ticket.spot.unpark()
            ticket.status = TicketStatus.CLOSED
            del self.active_tickets[ticket.id]
            return ticket.parking_fee


class EntryGate:
    def __init__(self, id: str, parking_lot: ParkingLot) -> None:
        self.id = id
        self.parking_lot = parking_lot

    def enter(self, vechicle: Vechicle) -> ParkingTicket:
        return self.parking_lot.park_vechicle(vechicle)


class ExitGate:
    def __init__(self, id: str, parking_lot: ParkingLot) -> None:
        self.id = id
        self.parking_lot = parking_lot

    def exit(self, ticket: ParkingTicket, exit_time: float) -> float:
        return self.parking_lot.unpark_vechicle(ticket, exit_time)


def fmt(availability: Dict[SpotType, int]) -> str:
    return "{" + ", ".join(f"{k.value}={v}" for k, v in availability.items()) + "}"


def main() -> None:
    lot = ParkingLot("LOT-1", FirstAvailableStratetgy(), HourlyPricingStrategy(), PaymentService())

    f1 = ParkingFloor("F1")
    f1.spots += [ParkingSpot("F1-S1", SpotType.SMALL), ParkingSpot("F1-M1", SpotType.MEDIUM),
                 ParkingSpot("F1-L1", SpotType.LARGE)]
    f2 = ParkingFloor("F2")
    f2.spots += [ParkingSpot("F2-M1", SpotType.MEDIUM), ParkingSpot("F2-L1", SpotType.LARGE)]
    lot.floors += [f1, f2]

    entry = EntryGate("IN-1", lot)
    exit_gate = ExitGate("OUT-1", lot)
    lot.entry_gates.append(entry)
    lot.exit_gates.append(exit_gate)

    bike = entry.enter(Vechicle("BIKE-1", VechicleType.BIKE))
    car1 = entry.enter(Vechicle("CAR-1", VechicleType.CAR))
    truck = entry.enter(Vechicle("TRUCK-1", VechicleType.TRUCK))
    car2 = entry.enter(Vechicle("CAR-2", VechicleType.CAR))
    print(f"Bike -> {bike.spot.id}, Car1 -> {car1.spot.id}, Truck -> {truck.spot.id}, Car2 -> {car2.spot.id}")
    print(f"F1 availability: {fmt(f1.get_availability())}")
    print(f"F2 availability: {fmt(f2.get_availability())}")

    fee = exit_gate.exit(car1, car1.entry_time + 150 * 60)
    print(f"Car1 fee: {fee}, ticket {car1.status.value}")
    print(f"F1 availability: {fmt(f1.get_availability())}")

    try:
        entry.enter(Vechicle("TRUCK-2", VechicleType.TRUCK))
        entry.enter(Vechicle("TRUCK-3", VechicleType.TRUCK))
    except RuntimeError as e:
        print(f"Error: {e}")


if __name__ == "__main__":
    main()
