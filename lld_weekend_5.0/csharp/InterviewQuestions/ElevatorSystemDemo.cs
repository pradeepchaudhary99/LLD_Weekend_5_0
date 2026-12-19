// =====================================================================
// TOPIC: Elevator system (LLD interview question).
// Multiple elevators run independently; a pluggable scheduling strategy
// (Strategy pattern) picks which elevator serves a hall request. Each
// elevator keeps two sorted stop sets (up / down) and sweeps in one
// direction at a time, like a real lift (SCAN-style).
//
// C# note: Java's TreeSet<Integer> maps to SortedSet<int>, and
// `synchronized` methods map to lock(_sync) blocks.
// =====================================================================

using System;
using System.Collections.Generic;

namespace LldWeekend.ElevatorSystemDemo
{
    public enum Direction { UP, DOWN, IDLE }

    public enum DoorState { OPEN, CLOSED }

    public class Request
    {
        public int Floor { get; }
        public Direction Direction { get; }

        public Request(int floor, Direction direction)
        {
            Floor = floor;
            Direction = direction;
        }
    }

    public class Door
    {
        public DoorState State { get; private set; } = DoorState.CLOSED;

        public void Open()
        {
            State = DoorState.OPEN;
            Console.WriteLine("  Door " + State);
        }

        public void Close()
        {
            State = DoorState.CLOSED;
            Console.WriteLine("  Door " + State);
        }
    }

    public class Elevator
    {
        private readonly object _sync = new();
        private int _currentFloor;
        private Direction _direction = Direction.IDLE;
        private readonly Door _door = new();

        private readonly SortedSet<int> _upStops = new();   // increasing order
        private readonly SortedSet<int> _downStops = new(); // decreasing order (read from the top)

        public int Id { get; }

        public int CurrentFloor
        {
            get { lock (_sync) { return _currentFloor; } }
        }

        public Elevator(int id, int currentFloor)
        {
            Id = id;
            _currentFloor = currentFloor;
        }

        public void AddRequest(Request request)
        {
            lock (_sync)
            {
                if (request.Floor > _currentFloor)
                    _upStops.Add(request.Floor);
                else if (request.Floor < _currentFloor)
                    _downStops.Add(request.Floor);
                else
                    Stop();
            }
        }

        private void Move()
        {
            lock (_sync)
            {
                _currentFloor += (_direction == Direction.UP) ? 1 : -1;
                Console.WriteLine("Elevator " + Id + " moving " + _direction + " to floor " + _currentFloor);
            }
        }

        private void Stop()
        {
            Console.WriteLine("Elevator " + Id + " stopped at floor " + _currentFloor);
            _door.Open();
            _door.Close();
        }

        public void ProcessNextRequest()
        {
            lock (_sync)
            {
                if (_direction == Direction.IDLE)
                {
                    if (_upStops.Count > 0) _direction = Direction.UP;
                    else if (_downStops.Count > 0) _direction = Direction.DOWN;
                    else return;
                }

                if (_direction == Direction.UP)
                {
                    if (_upStops.Count == 0)
                    {
                        _direction = _downStops.Count == 0 ? Direction.IDLE : Direction.DOWN;
                        return;
                    }
                    Move();
                    if (_upStops.Remove(_currentFloor)) Stop();
                }
                else
                {
                    if (_downStops.Count == 0)
                    {
                        _direction = _upStops.Count == 0 ? Direction.IDLE : Direction.UP;
                        return;
                    }
                    Move();
                    if (_downStops.Remove(_currentFloor)) Stop();
                }

                if (_upStops.Count == 0 && _downStops.Count == 0)
                {
                    _direction = Direction.IDLE;
                    Console.WriteLine("Elevator " + Id + " is IDLE at floor " + _currentFloor);
                }
            }
        }
    }

    public interface ISchedulingStrategy
    {
        Elevator SelectElevator(List<Elevator> elevators, Request request);
    }

    public class NearestElevatorStrategy : ISchedulingStrategy
    {
        public Elevator SelectElevator(List<Elevator> elevators, Request request)
        {
            Elevator best = null;
            foreach (var e in elevators)
            {
                if (best == null ||
                    Math.Abs(e.CurrentFloor - request.Floor) < Math.Abs(best.CurrentFloor - request.Floor))
                {
                    best = e;
                }
            }
            return best;
        }
    }

    public class ElevatorSystem
    {
        private readonly List<Elevator> _elevators;
        private readonly ISchedulingStrategy _strategy;

        public ElevatorSystem(List<Elevator> elevators, ISchedulingStrategy strategy)
        {
            _elevators = elevators;
            _strategy = strategy;
        }

        public void RequestElevator(int floor, Direction direction)
        {
            var request = new Request(floor, direction);
            var elevator = _strategy.SelectElevator(_elevators, request);
            Console.WriteLine("Request at floor " + floor + " " + direction + " -> Elevator " + elevator.Id);
            elevator.AddRequest(request);
        }

        public void SelectDestination(int elevatorId, int floor)
        {
            var elevator = _elevators[elevatorId];
            Console.WriteLine("Elevator " + elevatorId + " destination selected: floor " + floor);
            elevator.AddRequest(new Request(floor, Direction.IDLE));
        }

        public void Step()
        {
            foreach (var e in _elevators)
                e.ProcessNextRequest();
        }
    }

    public static class Program
    {
        public static void Main()
        {
            var elevators = new List<Elevator>
            {
                new Elevator(0, 0),
                new Elevator(1, 10)
            };
            var system = new ElevatorSystem(elevators, new NearestElevatorStrategy());

            system.RequestElevator(3, Direction.UP);
            system.RequestElevator(8, Direction.DOWN);
            system.SelectDestination(0, 5);
            system.SelectDestination(1, 6);

            for (int i = 0; i < 12; i++)
                system.Step();
        }
    }
}
