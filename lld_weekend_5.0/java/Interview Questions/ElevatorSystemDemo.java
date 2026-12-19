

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

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

enum Direction{
    UP, DOWN, IDLE
}

enum DoorState{
    OPEN, CLOSED 
}

class Request{
    int floor;
    Direction direction;

    Request(int floor, Direction direction){
        this.floor = floor;
        this.direction = direction;
    }
}

class Door{
    DoorState state = DoorState.CLOSED;

    public void open(){
        state = DoorState.OPEN;
        System.out.println("  Door " + state);
    }

    public void close(){
        state = DoorState.CLOSED;
        System.out.println("  Door " + state);
    }
}

class Elevator{
    private int id; // elevator system will be managing this elevator 
    private int currentFloor;
    private Direction direction = Direction.IDLE;
    private Door door = new Door(); // 

    private TreeSet<Integer> upStops = new TreeSet<>(); // Increasing order 
    private TreeSet<Integer> downStops = new TreeSet<>(); // decreasing order (read from the top)

    Elevator(int id, int currentFloor){
        this.id = id;
        this.currentFloor = currentFloor;
    }

    int getId(){
        return id;
    }

    int getCurrentFloor(){
        return currentFloor;
    }

    synchronized void addRequest(Request request){
        if(request.floor > currentFloor){
            upStops.add(request.floor);
        } else if(request.floor < currentFloor){
            downStops.add(request.floor);
        } else {
            stop();
        }
    }

    synchronized void move(){
        currentFloor += (direction == Direction.UP) ? 1 : -1;
        System.out.println("Elevator " + id + " moving " + direction + " to floor " + currentFloor);
    }

    void stop(){
        System.out.println("Elevator " + id + " stopped at floor " + currentFloor);
        door.open();
        door.close();
    }

    synchronized void processNextRequest(){
        if(direction == Direction.IDLE){
            if(!upStops.isEmpty()) direction = Direction.UP;
            else if(!downStops.isEmpty()) direction = Direction.DOWN;
            else return;
        }

        if(direction == Direction.UP){
            if(upStops.isEmpty()){
                direction = downStops.isEmpty() ? Direction.IDLE : Direction.DOWN;
                return;
            }
            move();
            if(upStops.remove(currentFloor)) stop();
        } else {
            if(downStops.isEmpty()){
                direction = upStops.isEmpty() ? Direction.IDLE : Direction.UP;
                return;
            }
            move();
            if(downStops.remove(currentFloor)) stop();
        }

        if(upStops.isEmpty() && downStops.isEmpty()){
            direction = Direction.IDLE;
            System.out.println("Elevator " + id + " is IDLE at floor " + currentFloor);
        }
    }
}

interface SchedulingStrategy{
    Elevator selectElevator(List<Elevator> elevators, Request request);
}

class NearestElevatorStrategy implements SchedulingStrategy{
    public Elevator selectElevator(List<Elevator> elevators, Request request){
        Elevator best = null;
        for(Elevator e : elevators){
            if(best == null || Math.abs(e.getCurrentFloor() - request.floor) < Math.abs(best.getCurrentFloor() - request.floor)){
                best = e;
            }
        }
        return best;
    }
}

class ElevatorSystem{
    List<Elevator> elevators = new ArrayList<>(); 
    SchedulingStrategy strategy;

    ElevatorSystem(List<Elevator> elevators, SchedulingStrategy strategy){
        this.elevators = elevators;
        this.strategy = strategy;
    }

    public void requestElevator(int floor, Direction direction){
        Request request = new Request(floor, direction);
        Elevator elevator = strategy.selectElevator(elevators, request);
        System.out.println("Request at floor " + floor + " " + direction + " -> Elevator " + elevator.getId());
        elevator.addRequest(request);
    }

    public void selectDestination(int elevatorId, int floor){
        Elevator elevator = elevators.get(elevatorId);
        System.out.println("Elevator " + elevatorId + " destination selected: floor " + floor);
        elevator.addRequest(new Request(floor, Direction.IDLE));
    }

    public void step(){
        for(Elevator e : elevators){
            e.processNextRequest();
        }
    }
}


public class ElevatorSystemDemo {
    public static void main(String[] args) {
        List<Elevator> elevators = new ArrayList<>();
        elevators.add(new Elevator(0, 0));
        elevators.add(new Elevator(1, 10));
        ElevatorSystem system = new ElevatorSystem(elevators, new NearestElevatorStrategy());

        system.requestElevator(3, Direction.UP);
        system.requestElevator(8, Direction.DOWN);
        system.selectDestination(0, 5);
        system.selectDestination(1, 6);

        for(int i = 0; i < 12; i++){
            system.step();
        }
    }
}
