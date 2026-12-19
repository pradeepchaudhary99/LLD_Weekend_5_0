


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

enum VechicleType{
    BIKE,CAR,TRUCK 
}

class Vechicle{
     String registrationNumber;
     VechicleType type; 
}

enum SpotType{
    SMALL, MEDIUM, LARGE 
}


class ParkingSpot{
    String id;
    SpotType type;
    boolean isFree;

    synchronized boolean park(Vechicle vechicle);
    synchronized void unpark();
    synchronized boolean isAvailable();

    boolean canFit(Vechicle vechicle);
}

class ParkingFloor{
    String id;
    List<ParkingSpot> spots;
    
    List<ParkingSpot> getAvailableSpots();

    Map<SpotType, Integer> getAvailability();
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
}


class ParkingLot{
    String id; 

    List<ParkingFloor> floors;
    List<EntryGate> entryGates;
    List<ExitGate> exitGates;

    Map<String, ParkingTicket> activeTickets;

    ParkingStratetgy parkingStratetgy;
    PricingStrategy pricingStrategy;
    PaymentService paymentService; 

    ParkingTicket parkVechicle(Vechicle vechicle){
        ParkingSpot spot = parkingStratetgy.getSlot(floors);
        spot.park(vechicle);
        Ticket ticket = new Ticket(spot, vechicle, d);
        return ticket;

    }
}

class Entrygate{
    String id;
    ParkingLot parkingLot;

    ParkingTicket enter(Vechicle vechicle);
}