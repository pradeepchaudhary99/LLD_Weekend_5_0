

/*
Functional Requirement:
Should support multiple elevators in the building
Users can request an elevator from any floor
Users can select destination floor inside an elevator 
Assign the elevator based on different elevator selection strategy 

Elevators can Move UP, DOWN or Remain IDLE
Elevators can open and close doors at each floor where need to stop 

-- Handle multiple request concurrently --
-- Multiple elvators are running indepedently.

-- out of scope ----
System should support display for each elevators 
Emergency Handling 
Power outage Handling 


Non-Functional:
Thread safety 
Minimum waiting time  : Different algorithms 
Extensiblity of scheduling algorithm 

--> out of scope --
Safe elevator movement 
Power  


Core Entities: 
ElevatorSystem 
Elevator
    Button<>
    List<Door>
    addRequest(Request request){

    } 
Request 
SchedulingStrategy 
Display 

Relationship:
ElevatorSystem has elevators 


*/

enum Direction{
    UP, DOWN, IDLE
}

enum DoorState{
    OPEN, CLOSED 
}

class Request{
    int floor;
    Direction direction;
}

class Door{
    DoorState state;
    public void open();
    public void close();
}

class Elevator{
    private int id; // elevator system will be managing this elevator 
    private int currentFloor;
    private int Direction direction;
    private Door door; // 
    
    List<Display> displays; // display objects of all the floors of that channel



    MinHeap upStops; // sorted set // Increasing order 
    MaxHeap downStops; //  sorted set // decreasing order 
    
    void addRequest(Request request){

    }

    void move();

    void stop();

    void processNextRequest();
}

interface SchedulingStrategy{
    Elevator selectElevator(List<Elevator> elevators, Request request);
}

class ElevatorSystem{
    List<Elevator> elevators; 
    SchedulingStrategy strategy;

    public void requestElevator(int floor, Direction direction){

    }

    public void selectDestination()


}


public class ElevatorSystemDemo {
    
}
