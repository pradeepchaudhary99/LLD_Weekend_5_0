// =====================================================================
// TOPIC: Elevator system (LLD interview question).
// An ElevatorSystem owns several Elevators and uses a pluggable
// SchedulingStrategy (Strategy pattern) to pick which one serves a
// request. Each elevator keeps up/down stop sets, moves one floor per
// step(), and opens/closes its door at every stop.
//
// JS note: Node is single-threaded, so Java's `synchronized` is not
// needed here. Enums are frozen objects; TreeSet becomes a plain Set
// because stops are removed by floor and never iterated in order.
// =====================================================================

"use strict";

const Direction = Object.freeze({ UP: "UP", DOWN: "DOWN", IDLE: "IDLE" });
const DoorState = Object.freeze({ OPEN: "OPEN", CLOSED: "CLOSED" });

class Request {
  constructor(floor, direction) {
    this.floor = floor;
    this.direction = direction;
  }
}

class Door {
  state = DoorState.CLOSED;

  open() {
    this.state = DoorState.OPEN;
    console.log(`  Door ${this.state}`);
  }

  close() {
    this.state = DoorState.CLOSED;
    console.log(`  Door ${this.state}`);
  }
}

class Elevator {
  #id;
  #currentFloor;
  #direction = Direction.IDLE;
  #door = new Door();
  #upStops = new Set();
  #downStops = new Set();

  constructor(id, currentFloor) {
    this.#id = id;
    this.#currentFloor = currentFloor;
  }

  get id() {
    return this.#id;
  }

  get currentFloor() {
    return this.#currentFloor;
  }

  addRequest(request) {
    if (request.floor > this.#currentFloor) {
      this.#upStops.add(request.floor);
    } else if (request.floor < this.#currentFloor) {
      this.#downStops.add(request.floor);
    } else {
      this.#stop();
    }
  }

  #move() {
    this.#currentFloor += this.#direction === Direction.UP ? 1 : -1;
    console.log(`Elevator ${this.#id} moving ${this.#direction} to floor ${this.#currentFloor}`);
  }

  #stop() {
    console.log(`Elevator ${this.#id} stopped at floor ${this.#currentFloor}`);
    this.#door.open();
    this.#door.close();
  }

  processNextRequest() {
    if (this.#direction === Direction.IDLE) {
      if (this.#upStops.size > 0) this.#direction = Direction.UP;
      else if (this.#downStops.size > 0) this.#direction = Direction.DOWN;
      else return;
    }

    if (this.#direction === Direction.UP) {
      if (this.#upStops.size === 0) {
        this.#direction = this.#downStops.size === 0 ? Direction.IDLE : Direction.DOWN;
        return;
      }
      this.#move();
      if (this.#upStops.delete(this.#currentFloor)) this.#stop();
    } else {
      if (this.#downStops.size === 0) {
        this.#direction = this.#upStops.size === 0 ? Direction.IDLE : Direction.UP;
        return;
      }
      this.#move();
      if (this.#downStops.delete(this.#currentFloor)) this.#stop();
    }

    if (this.#upStops.size === 0 && this.#downStops.size === 0) {
      this.#direction = Direction.IDLE;
      console.log(`Elevator ${this.#id} is IDLE at floor ${this.#currentFloor}`);
    }
  }
}

// Strategy contract (implicit): selectElevator(elevators, request) -> Elevator
class NearestElevatorStrategy {
  selectElevator(elevators, request) {
    let best = null;
    for (const e of elevators) {
      if (best === null ||
          Math.abs(e.currentFloor - request.floor) < Math.abs(best.currentFloor - request.floor)) {
        best = e;
      }
    }
    return best;
  }
}

class ElevatorSystem {
  constructor(elevators, strategy) {
    this.elevators = elevators;
    this.strategy = strategy;
  }

  requestElevator(floor, direction) {
    const request = new Request(floor, direction);
    const elevator = this.strategy.selectElevator(this.elevators, request);
    console.log(`Request at floor ${floor} ${direction} -> Elevator ${elevator.id}`);
    elevator.addRequest(request);
  }

  selectDestination(elevatorId, floor) {
    const elevator = this.elevators[elevatorId];
    console.log(`Elevator ${elevatorId} destination selected: floor ${floor}`);
    elevator.addRequest(new Request(floor, Direction.IDLE));
  }

  step() {
    for (const e of this.elevators) e.processNextRequest();
  }
}

const system = new ElevatorSystem(
  [new Elevator(0, 0), new Elevator(1, 10)],
  new NearestElevatorStrategy()
);

system.requestElevator(3, Direction.UP);
system.requestElevator(8, Direction.DOWN);
system.selectDestination(0, 5);
system.selectDestination(1, 6);

for (let i = 0; i < 12; i++) system.step();
