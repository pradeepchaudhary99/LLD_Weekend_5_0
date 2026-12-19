"""
TOPIC: Elevator system (LLD interview question).
Multiple elevators, each with its own up/down stop sets and a door. A
pluggable SchedulingStrategy (Strategy pattern) picks which elevator serves
a request; ElevatorSystem steps all elevators independently.

Python note: sorted stop sets are plain sets; min()/max() pick the next stop.
"""

from abc import ABC, abstractmethod
from enum import Enum
from threading import RLock
from typing import List


class Direction(Enum):
    UP = "UP"
    DOWN = "DOWN"
    IDLE = "IDLE"


class DoorState(Enum):
    OPEN = "OPEN"
    CLOSED = "CLOSED"


class Request:
    def __init__(self, floor: int, direction: Direction) -> None:
        self.floor = floor
        self.direction = direction


class Door:
    def __init__(self) -> None:
        self.state = DoorState.CLOSED

    def open(self) -> None:
        self.state = DoorState.OPEN
        print(f"  Door {self.state.value}")

    def close(self) -> None:
        self.state = DoorState.CLOSED
        print(f"  Door {self.state.value}")


class Elevator:
    def __init__(self, id: int, current_floor: int) -> None:
        self._id = id
        self._current_floor = current_floor
        self._direction = Direction.IDLE
        self._door = Door()
        self._up_stops: set = set()
        self._down_stops: set = set()
        self._lock = RLock()

    @property
    def id(self) -> int:
        return self._id

    @property
    def current_floor(self) -> int:
        return self._current_floor

    def add_request(self, request: Request) -> None:
        with self._lock:
            if request.floor > self._current_floor:
                self._up_stops.add(request.floor)
            elif request.floor < self._current_floor:
                self._down_stops.add(request.floor)
            else:
                self.stop()

    def move(self) -> None:
        with self._lock:
            self._current_floor += 1 if self._direction == Direction.UP else -1
            print(f"Elevator {self._id} moving {self._direction.value} to floor {self._current_floor}")

    def stop(self) -> None:
        print(f"Elevator {self._id} stopped at floor {self._current_floor}")
        self._door.open()
        self._door.close()

    def process_next_request(self) -> None:
        with self._lock:
            if self._direction == Direction.IDLE:
                if self._up_stops:
                    self._direction = Direction.UP
                elif self._down_stops:
                    self._direction = Direction.DOWN
                else:
                    return

            if self._direction == Direction.UP:
                if not self._up_stops:
                    self._direction = Direction.DOWN if self._down_stops else Direction.IDLE
                    return
                self.move()
                if self._current_floor in self._up_stops:
                    self._up_stops.remove(self._current_floor)
                    self.stop()
            else:
                if not self._down_stops:
                    self._direction = Direction.UP if self._up_stops else Direction.IDLE
                    return
                self.move()
                if self._current_floor in self._down_stops:
                    self._down_stops.remove(self._current_floor)
                    self.stop()

            if not self._up_stops and not self._down_stops:
                self._direction = Direction.IDLE
                print(f"Elevator {self._id} is IDLE at floor {self._current_floor}")


class SchedulingStrategy(ABC):
    @abstractmethod
    def select_elevator(self, elevators: List[Elevator], request: Request) -> Elevator: ...


class NearestElevatorStrategy(SchedulingStrategy):
    def select_elevator(self, elevators: List[Elevator], request: Request) -> Elevator:
        return min(elevators, key=lambda e: abs(e.current_floor - request.floor))


class ElevatorSystem:
    def __init__(self, elevators: List[Elevator], strategy: SchedulingStrategy) -> None:
        self.elevators = elevators
        self.strategy = strategy

    def request_elevator(self, floor: int, direction: Direction) -> None:
        request = Request(floor, direction)
        elevator = self.strategy.select_elevator(self.elevators, request)
        print(f"Request at floor {floor} {direction.value} -> Elevator {elevator.id}")
        elevator.add_request(request)

    def select_destination(self, elevator_id: int, floor: int) -> None:
        elevator = self.elevators[elevator_id]
        print(f"Elevator {elevator_id} destination selected: floor {floor}")
        elevator.add_request(Request(floor, Direction.IDLE))

    def step(self) -> None:
        for e in self.elevators:
            e.process_next_request()


def main() -> None:
    system = ElevatorSystem([Elevator(0, 0), Elevator(1, 10)], NearestElevatorStrategy())

    system.request_elevator(3, Direction.UP)
    system.request_elevator(8, Direction.DOWN)
    system.select_destination(0, 5)
    system.select_destination(1, 6)

    for _ in range(12):
        system.step()


if __name__ == "__main__":
    main()
