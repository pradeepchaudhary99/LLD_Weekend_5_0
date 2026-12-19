// =====================================================================
// TOPIC: Elevator system (LLD interview question).
// An ElevatorSystem owns several Elevators. A SchedulingStrategy picks
// which elevator serves a hall request (here: nearest). Each elevator
// keeps up/down stop sets and moves one floor per step(), opening and
// closing its door at every stop. Elevator methods are mutex-guarded so
// requests can arrive concurrently while elevators run independently.
//
// Go note: Java's synchronized methods become an explicit sync.Mutex
// field; enums become typed constants with a String() method, and the
// TreeSet stops become sets (map[int]struct{}) since only membership
// and emptiness are used.
// =====================================================================

package main

import (
	"fmt"
	"sync"
)

type Direction int

const (
	Up Direction = iota
	Down
	Idle
)

func (d Direction) String() string {
	return [...]string{"UP", "DOWN", "IDLE"}[d]
}

type DoorState int

const (
	Open DoorState = iota
	Closed
)

func (s DoorState) String() string {
	return [...]string{"OPEN", "CLOSED"}[s]
}

type Request struct {
	Floor     int
	Direction Direction
}

type Door struct {
	state DoorState
}

func (d *Door) Open() {
	d.state = Open
	fmt.Println("  Door", d.state)
}

func (d *Door) Close() {
	d.state = Closed
	fmt.Println("  Door", d.state)
}

type Elevator struct {
	mu           sync.Mutex
	id           int
	currentFloor int
	direction    Direction
	door         Door
	upStops      map[int]struct{}
	downStops    map[int]struct{}
}

func NewElevator(id, currentFloor int) *Elevator {
	return &Elevator{
		id:           id,
		currentFloor: currentFloor,
		direction:    Idle,
		door:         Door{state: Closed},
		upStops:      map[int]struct{}{},
		downStops:    map[int]struct{}{},
	}
}

func (e *Elevator) ID() int { return e.id }

func (e *Elevator) CurrentFloor() int {
	e.mu.Lock()
	defer e.mu.Unlock()
	return e.currentFloor
}

func (e *Elevator) AddRequest(r Request) {
	e.mu.Lock()
	defer e.mu.Unlock()
	switch {
	case r.Floor > e.currentFloor:
		e.upStops[r.Floor] = struct{}{}
	case r.Floor < e.currentFloor:
		e.downStops[r.Floor] = struct{}{}
	default:
		e.stop()
	}
}

// move and stop assume the caller already holds e.mu.
func (e *Elevator) move() {
	if e.direction == Up {
		e.currentFloor++
	} else {
		e.currentFloor--
	}
	fmt.Printf("Elevator %d moving %v to floor %d\n", e.id, e.direction, e.currentFloor)
}

func (e *Elevator) stop() {
	fmt.Printf("Elevator %d stopped at floor %d\n", e.id, e.currentFloor)
	e.door.Open()
	e.door.Close()
}

// takeStop removes floor from the set and reports whether it was there.
func takeStop(stops map[int]struct{}, floor int) bool {
	_, ok := stops[floor]
	delete(stops, floor)
	return ok
}

func (e *Elevator) ProcessNextRequest() {
	e.mu.Lock()
	defer e.mu.Unlock()

	if e.direction == Idle {
		switch {
		case len(e.upStops) > 0:
			e.direction = Up
		case len(e.downStops) > 0:
			e.direction = Down
		default:
			return
		}
	}

	if e.direction == Up {
		if len(e.upStops) == 0 {
			e.direction = Idle
			if len(e.downStops) > 0 {
				e.direction = Down
			}
			return
		}
		e.move()
		if takeStop(e.upStops, e.currentFloor) {
			e.stop()
		}
	} else {
		if len(e.downStops) == 0 {
			e.direction = Idle
			if len(e.upStops) > 0 {
				e.direction = Up
			}
			return
		}
		e.move()
		if takeStop(e.downStops, e.currentFloor) {
			e.stop()
		}
	}

	if len(e.upStops) == 0 && len(e.downStops) == 0 {
		e.direction = Idle
		fmt.Printf("Elevator %d is IDLE at floor %d\n", e.id, e.currentFloor)
	}
}

type SchedulingStrategy interface {
	SelectElevator(elevators []*Elevator, r Request) *Elevator
}

type NearestElevatorStrategy struct{}

func abs(n int) int {
	if n < 0 {
		return -n
	}
	return n
}

func (NearestElevatorStrategy) SelectElevator(elevators []*Elevator, r Request) *Elevator {
	var best *Elevator
	for _, e := range elevators {
		if best == nil || abs(e.CurrentFloor()-r.Floor) < abs(best.CurrentFloor()-r.Floor) {
			best = e
		}
	}
	return best
}

type ElevatorSystem struct {
	elevators []*Elevator
	strategy  SchedulingStrategy
}

func NewElevatorSystem(elevators []*Elevator, strategy SchedulingStrategy) *ElevatorSystem {
	return &ElevatorSystem{elevators: elevators, strategy: strategy}
}

func (s *ElevatorSystem) RequestElevator(floor int, direction Direction) {
	r := Request{Floor: floor, Direction: direction}
	e := s.strategy.SelectElevator(s.elevators, r)
	fmt.Printf("Request at floor %d %v -> Elevator %d\n", floor, direction, e.ID())
	e.AddRequest(r)
}

func (s *ElevatorSystem) SelectDestination(elevatorID, floor int) {
	e := s.elevators[elevatorID]
	fmt.Printf("Elevator %d destination selected: floor %d\n", elevatorID, floor)
	e.AddRequest(Request{Floor: floor, Direction: Idle})
}

func (s *ElevatorSystem) Step() {
	for _, e := range s.elevators {
		e.ProcessNextRequest()
	}
}

func main() {
	system := NewElevatorSystem(
		[]*Elevator{NewElevator(0, 0), NewElevator(1, 10)},
		NearestElevatorStrategy{},
	)

	system.RequestElevator(3, Up)
	system.RequestElevator(8, Down)
	system.SelectDestination(0, 5)
	system.SelectDestination(1, 6)

	for i := 0; i < 12; i++ {
		system.Step()
	}
}
