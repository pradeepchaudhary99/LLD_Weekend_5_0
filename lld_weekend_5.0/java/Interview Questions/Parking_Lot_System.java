


/*
Parking Lot System 
Functional Requirements:
    - Support multiple parking floors : Multi-level parking floors 
    - Support multiple vechicle types: Bike, Car, Truck etc 
    - support multiple types of parking spots 
    - Parking lot should support different types of parking strategy
    - Parking lot should support multiple entry exit gate. 
    - EntryGate should trigger the parking of vechicle and generate the ticket 
    - ExitGate should generate Bill and collect the payment 


    // Display avaiable parking spots on a screen 


Non-Functional:
    Thread safety 
    Extensibility 
    Correctness
    Maintainbility



Core Entitites:
    ParkingLot : Manages floors and parking operations
    ParkingFloor 
        List<ParkingSpot>
    Vechicle : stores vechicle information 
    parkingTicket : Tracks parking session 
    EntryGate
    ExitGate 
    ParkingStratetgy
    PricingStratetgy
    PaymentService 


*/

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

enum VechicleType{
    BIKE,CAR,TRUCK 
}

class Vechicle{
     String registrationNumber;
     VechicleType type; 

     Vechicle(String registrationNumber, VechicleType type){
         this.registrationNumber = registrationNumber;
         this.type = type;
     }
}

enum SpotType{
    SMALL, MEDIUM, LARGE 
}


class ParkingSpot{
    String id;
    SpotType type;
    boolean isFree = true;
    Vechicle vechicle;

    ParkingSpot(String id, SpotType type){
        this.id = id;
        this.type = type;
    }

    synchronized boolean park(Vechicle vechicle){
        if(!isFree || !canFit(vechicle)) return false;
        this.vechicle = vechicle;
        isFree = false;
        return true;
    }

    synchronized void unpark(){
        vechicle = null;
        isFree = true;
    }

    synchronized boolean isAvailable(){
        return isFree;
    }

    boolean canFit(Vechicle vechicle){
        switch(vechicle.type){
            case BIKE: return true;
            case CAR: return type != SpotType.SMALL;
            default: return type == SpotType.LARGE;
        }
    }
}

class ParkingFloor{
    String id;
    List<ParkingSpot> spots = new ArrayList<>();

    ParkingFloor(String id){
        this.id = id;
    }
    
    List<ParkingSpot> getAvailableSpots(){
        List<ParkingSpot> available = new ArrayList<>();
        for(ParkingSpot spot : spots){
            if(spot.isAvailable()) available.add(spot);
        }
        return available;
    }

    Map<SpotType, Integer> getAvailability(){
        Map<SpotType, Integer> availability = new EnumMap<>(SpotType.class);
        for(SpotType type : SpotType.values()){
            availability.put(type, 0);
        }
        for(ParkingSpot spot : getAvailableSpots()){
            availability.put(spot.type, availability.get(spot.type) + 1);
        }
        return availability;
    }
}

enum TicketStatus{
    ACTIVE, PAYMENT_PENDING, CLOSED
}


class ParkingTicket{
    String id;
    Vechicle vechicle;
    ParkingSpot spot;
    long entryTime;
    TicketStatus status;
    double parkingFee;

    ParkingTicket(String id, Vechicle vechicle, ParkingSpot spot, long entryTime){
        this.id = id;
        this.vechicle = vechicle;
        this.spot = spot;
        this.entryTime = entryTime;
        this.status = TicketStatus.ACTIVE;
    }
}

interface ParkingStratetgy{
    ParkingSpot getSlot(List<ParkingFloor> floors, Vechicle vechicle);
}

class FirstAvailableStratetgy implements ParkingStratetgy{
    public ParkingSpot getSlot(List<ParkingFloor> floors, Vechicle vechicle){
        for(ParkingFloor floor : floors){
            for(ParkingSpot spot : floor.getAvailableSpots()){
                if(spot.canFit(vechicle)) return spot;
            }
        }
        return null;
    }
}

interface PricingStrategy{
    double calculateFee(ParkingTicket ticket, long exitTime);
}

class HourlyPricingStrategy implements PricingStrategy{
    public double calculateFee(ParkingTicket ticket, long exitTime){
        long hours = Math.max(1, (long) Math.ceil((exitTime - ticket.entryTime) / 3600000.0));
        double rate;
        switch(ticket.spot.type){
            case SMALL: rate = 10; break;
            case MEDIUM: rate = 20; break;
            default: rate = 40;
        }
        return hours * rate;
    }
}

class PaymentService{
    boolean pay(ParkingTicket ticket, double amount){
        System.out.println("Payment of " + amount + " received for ticket " + ticket.id);
        return true;
    }
}


class ParkingLot{
    String id; 

    List<ParkingFloor> floors = new ArrayList<>();
    List<EntryGate> entryGates = new ArrayList<>();
    List<ExitGate> exitGates = new ArrayList<>();

    Map<String, ParkingTicket> activeTickets = new HashMap<>();

    ParkingStratetgy parkingStratetgy;
    PricingStrategy pricingStrategy;
    PaymentService paymentService; 

    private int ticketCounter = 0;

    ParkingLot(String id, ParkingStratetgy parkingStratetgy, PricingStrategy pricingStrategy, PaymentService paymentService){
        this.id = id;
        this.parkingStratetgy = parkingStratetgy;
        this.pricingStrategy = pricingStrategy;
        this.paymentService = paymentService;
    }

    synchronized ParkingTicket parkVechicle(Vechicle vechicle){
        ParkingSpot spot = parkingStratetgy.getSlot(floors, vechicle);
        if(spot == null || !spot.park(vechicle)){
            throw new IllegalStateException("No parking spot available for " + vechicle.registrationNumber);
        }
        ParkingTicket ticket = new ParkingTicket("T" + (++ticketCounter), vechicle, spot, System.currentTimeMillis());
        activeTickets.put(ticket.id, ticket);
        return ticket;

    }

    synchronized double unparkVechicle(ParkingTicket ticket, long exitTime){
        ticket.parkingFee = pricingStrategy.calculateFee(ticket, exitTime);
        ticket.status = TicketStatus.PAYMENT_PENDING;
        paymentService.pay(ticket, ticket.parkingFee);
        ticket.spot.unpark();
        ticket.status = TicketStatus.CLOSED;
        activeTickets.remove(ticket.id);
        return ticket.parkingFee;
    }
}

class EntryGate{
    String id;
    ParkingLot parkingLot;

    EntryGate(String id, ParkingLot parkingLot){
        this.id = id;
        this.parkingLot = parkingLot;
    }

    ParkingTicket enter(Vechicle vechicle){
        return parkingLot.parkVechicle(vechicle);
    }
}

class ExitGate{
    String id;
    ParkingLot parkingLot;

    ExitGate(String id, ParkingLot parkingLot){
        this.id = id;
        this.parkingLot = parkingLot;
    }

    double exit(ParkingTicket ticket, long exitTime){
        return parkingLot.unparkVechicle(ticket, exitTime);
    }
}

public class Parking_Lot_System {
    public static void main(String[] args) {
        ParkingLot lot = new ParkingLot("LOT-1", new FirstAvailableStratetgy(), new HourlyPricingStrategy(), new PaymentService());

        ParkingFloor f1 = new ParkingFloor("F1");
        f1.spots.add(new ParkingSpot("F1-S1", SpotType.SMALL));
        f1.spots.add(new ParkingSpot("F1-M1", SpotType.MEDIUM));
        f1.spots.add(new ParkingSpot("F1-L1", SpotType.LARGE));
        ParkingFloor f2 = new ParkingFloor("F2");
        f2.spots.add(new ParkingSpot("F2-M1", SpotType.MEDIUM));
        f2.spots.add(new ParkingSpot("F2-L1", SpotType.LARGE));
        lot.floors.add(f1);
        lot.floors.add(f2);

        EntryGate entry = new EntryGate("IN-1", lot);
        ExitGate exit = new ExitGate("OUT-1", lot);
        lot.entryGates.add(entry);
        lot.exitGates.add(exit);

        ParkingTicket bike = entry.enter(new Vechicle("BIKE-1", VechicleType.BIKE));
        ParkingTicket car1 = entry.enter(new Vechicle("CAR-1", VechicleType.CAR));
        ParkingTicket truck = entry.enter(new Vechicle("TRUCK-1", VechicleType.TRUCK));
        ParkingTicket car2 = entry.enter(new Vechicle("CAR-2", VechicleType.CAR));
        System.out.println("Bike -> " + bike.spot.id + ", Car1 -> " + car1.spot.id + ", Truck -> " + truck.spot.id + ", Car2 -> " + car2.spot.id);
        System.out.println("F1 availability: " + f1.getAvailability());
        System.out.println("F2 availability: " + f2.getAvailability());

        double fee = exit.exit(car1, car1.entryTime + 150 * 60 * 1000L);
        System.out.println("Car1 fee: " + fee + ", ticket " + car1.status);
        System.out.println("F1 availability: " + f1.getAvailability());

        try {
            entry.enter(new Vechicle("TRUCK-2", VechicleType.TRUCK));
            entry.enter(new Vechicle("TRUCK-3", VechicleType.TRUCK));
        } catch (IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
