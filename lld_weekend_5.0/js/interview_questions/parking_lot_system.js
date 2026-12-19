// =====================================================================
// TOPIC: Parking lot system (LLD interview question).
// ParkingLot manages floors of spots. Entry/Exit gates delegate to it.
// Three pluggable strategies (Strategy pattern): ParkingStratetgy picks
// a spot, PricingStrategy computes the fee, PaymentService collects it.
// A ParkingTicket tracks one parking session (ACTIVE -> CLOSED).
//
// JS note: enums are frozen objects; interfaces are implicit (duck
// typing). Node is single-threaded, so Java's `synchronized` is not
// needed. Java prints doubles as 60.0 and enum maps as {A=0}, so the
// small formatters below keep the output identical. Original (mis)spelled
// names Vechicle / ParkingStratetgy are kept on purpose.
// =====================================================================

"use strict";

const VechicleType = Object.freeze({ BIKE: "BIKE", CAR: "CAR", TRUCK: "TRUCK" });
const SpotType = Object.freeze({ SMALL: "SMALL", MEDIUM: "MEDIUM", LARGE: "LARGE" });
const TicketStatus = Object.freeze({
  ACTIVE: "ACTIVE",
  PAYMENT_PENDING: "PAYMENT_PENDING",
  CLOSED: "CLOSED",
});

// Java-style double printing: 60 -> "60.0".
const formatDouble = (n) => (Number.isInteger(n) ? n.toFixed(1) : String(n));
// Java-style map printing: {SMALL=0, MEDIUM=1}.
const formatMap = (map) =>
  `{${[...map].map(([k, v]) => `${k}=${v}`).join(", ")}}`;

class Vechicle {
  constructor(registrationNumber, type) {
    this.registrationNumber = registrationNumber;
    this.type = type;
  }
}

class ParkingSpot {
  isFree = true;
  vechicle = null;

  constructor(id, type) {
    this.id = id;
    this.type = type;
  }

  park(vechicle) {
    if (!this.isFree || !this.canFit(vechicle)) return false;
    this.vechicle = vechicle;
    this.isFree = false;
    return true;
  }

  unpark() {
    this.vechicle = null;
    this.isFree = true;
  }

  isAvailable() {
    return this.isFree;
  }

  canFit(vechicle) {
    switch (vechicle.type) {
      case VechicleType.BIKE: return true;
      case VechicleType.CAR: return this.type !== SpotType.SMALL;
      default: return this.type === SpotType.LARGE;
    }
  }
}

class ParkingFloor {
  spots = [];

  constructor(id) {
    this.id = id;
  }

  getAvailableSpots() {
    return this.spots.filter((spot) => spot.isAvailable());
  }

  // Map keeps insertion order, so SMALL, MEDIUM, LARGE print in enum order.
  getAvailability() {
    const availability = new Map(Object.values(SpotType).map((t) => [t, 0]));
    for (const spot of this.getAvailableSpots()) {
      availability.set(spot.type, availability.get(spot.type) + 1);
    }
    return availability;
  }
}

class ParkingTicket {
  parkingFee = 0;

  constructor(id, vechicle, spot, entryTime) {
    this.id = id;
    this.vechicle = vechicle;
    this.spot = spot;
    this.entryTime = entryTime;
    this.status = TicketStatus.ACTIVE;
  }
}

// Contract (implicit): getSlot(floors, vechicle) -> ParkingSpot | null
class FirstAvailableStratetgy {
  getSlot(floors, vechicle) {
    for (const floor of floors) {
      for (const spot of floor.getAvailableSpots()) {
        if (spot.canFit(vechicle)) return spot;
      }
    }
    return null;
  }
}

// Contract (implicit): calculateFee(ticket, exitTime) -> number
class HourlyPricingStrategy {
  calculateFee(ticket, exitTime) {
    const hours = Math.max(1, Math.ceil((exitTime - ticket.entryTime) / 3600000));
    let rate;
    switch (ticket.spot.type) {
      case SpotType.SMALL: rate = 10; break;
      case SpotType.MEDIUM: rate = 20; break;
      default: rate = 40;
    }
    return hours * rate;
  }
}

class PaymentService {
  pay(ticket, amount) {
    console.log(`Payment of ${formatDouble(amount)} received for ticket ${ticket.id}`);
    return true;
  }
}

class ParkingLot {
  floors = [];
  entryGates = [];
  exitGates = [];
  activeTickets = new Map();
  #ticketCounter = 0;

  constructor(id, parkingStratetgy, pricingStrategy, paymentService) {
    this.id = id;
    this.parkingStratetgy = parkingStratetgy;
    this.pricingStrategy = pricingStrategy;
    this.paymentService = paymentService;
  }

  parkVechicle(vechicle) {
    const spot = this.parkingStratetgy.getSlot(this.floors, vechicle);
    if (spot === null || !spot.park(vechicle)) {
      throw new Error(`No parking spot available for ${vechicle.registrationNumber}`);
    }
    const ticket = new ParkingTicket(`T${++this.#ticketCounter}`, vechicle, spot, Date.now());
    this.activeTickets.set(ticket.id, ticket);
    return ticket;
  }

  unparkVechicle(ticket, exitTime) {
    ticket.parkingFee = this.pricingStrategy.calculateFee(ticket, exitTime);
    ticket.status = TicketStatus.PAYMENT_PENDING;
    this.paymentService.pay(ticket, ticket.parkingFee);
    ticket.spot.unpark();
    ticket.status = TicketStatus.CLOSED;
    this.activeTickets.delete(ticket.id);
    return ticket.parkingFee;
  }
}

class EntryGate {
  constructor(id, parkingLot) {
    this.id = id;
    this.parkingLot = parkingLot;
  }

  enter(vechicle) {
    return this.parkingLot.parkVechicle(vechicle);
  }
}

class ExitGate {
  constructor(id, parkingLot) {
    this.id = id;
    this.parkingLot = parkingLot;
  }

  exit(ticket, exitTime) {
    return this.parkingLot.unparkVechicle(ticket, exitTime);
  }
}

const lot = new ParkingLot(
  "LOT-1",
  new FirstAvailableStratetgy(),
  new HourlyPricingStrategy(),
  new PaymentService()
);

const f1 = new ParkingFloor("F1");
f1.spots.push(new ParkingSpot("F1-S1", SpotType.SMALL));
f1.spots.push(new ParkingSpot("F1-M1", SpotType.MEDIUM));
f1.spots.push(new ParkingSpot("F1-L1", SpotType.LARGE));
const f2 = new ParkingFloor("F2");
f2.spots.push(new ParkingSpot("F2-M1", SpotType.MEDIUM));
f2.spots.push(new ParkingSpot("F2-L1", SpotType.LARGE));
lot.floors.push(f1, f2);

const entry = new EntryGate("IN-1", lot);
const exit = new ExitGate("OUT-1", lot);
lot.entryGates.push(entry);
lot.exitGates.push(exit);

const bike = entry.enter(new Vechicle("BIKE-1", VechicleType.BIKE));
const car1 = entry.enter(new Vechicle("CAR-1", VechicleType.CAR));
const truck = entry.enter(new Vechicle("TRUCK-1", VechicleType.TRUCK));
const car2 = entry.enter(new Vechicle("CAR-2", VechicleType.CAR));
console.log(`Bike -> ${bike.spot.id}, Car1 -> ${car1.spot.id}, Truck -> ${truck.spot.id}, Car2 -> ${car2.spot.id}`);
console.log(`F1 availability: ${formatMap(f1.getAvailability())}`);
console.log(`F2 availability: ${formatMap(f2.getAvailability())}`);

const fee = exit.exit(car1, car1.entryTime + 150 * 60 * 1000);
console.log(`Car1 fee: ${formatDouble(fee)}, ticket ${car1.status}`);
console.log(`F1 availability: ${formatMap(f1.getAvailability())}`);

try {
  entry.enter(new Vechicle("TRUCK-2", VechicleType.TRUCK));
  entry.enter(new Vechicle("TRUCK-3", VechicleType.TRUCK));
} catch (e) {
  console.log(`Error: ${e.message}`);
}
