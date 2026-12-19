// =====================================================================
// TOPIC: Parking lot system (LLD interview question).
// A ParkingLot manages floors of spots. Entry gates park a vehicle
// (chosen by a ParkingStratetgy) and issue a ticket; exit gates compute
// the fee (PricingStrategy), take payment and free the spot. Strategies
// are interfaces, so new parking/pricing rules need no change to the lot.
//
// Go note: Java's synchronized methods map to sync.Mutex fields; enums
// are typed constants with String(); "no spot available" is a returned
// error instead of an exception; the EnumMap availability is a fixed
// array indexed by SpotType so printing order is deterministic.
// =====================================================================

package main

import (
	"errors"
	"fmt"
	"strconv"
	"strings"
	"sync"
	"time"
)

type VechicleType int

const (
	Bike VechicleType = iota
	Car
	Truck
)

type Vechicle struct {
	RegistrationNumber string
	Type               VechicleType
}

type SpotType int

const (
	Small SpotType = iota
	Medium
	Large
)

var spotTypes = []SpotType{Small, Medium, Large}

func (t SpotType) String() string {
	return [...]string{"SMALL", "MEDIUM", "LARGE"}[t]
}

type ParkingSpot struct {
	mu       sync.Mutex
	ID       string
	Type     SpotType
	free     bool
	vechicle *Vechicle
}

func NewParkingSpot(id string, t SpotType) *ParkingSpot {
	return &ParkingSpot{ID: id, Type: t, free: true}
}

func (s *ParkingSpot) Park(v *Vechicle) bool {
	s.mu.Lock()
	defer s.mu.Unlock()
	if !s.free || !s.CanFit(v) {
		return false
	}
	s.vechicle = v
	s.free = false
	return true
}

func (s *ParkingSpot) Unpark() {
	s.mu.Lock()
	defer s.mu.Unlock()
	s.vechicle = nil
	s.free = true
}

func (s *ParkingSpot) IsAvailable() bool {
	s.mu.Lock()
	defer s.mu.Unlock()
	return s.free
}

func (s *ParkingSpot) CanFit(v *Vechicle) bool {
	switch v.Type {
	case Bike:
		return true
	case Car:
		return s.Type != Small
	default:
		return s.Type == Large
	}
}

type ParkingFloor struct {
	ID    string
	Spots []*ParkingSpot
}

func (f *ParkingFloor) AvailableSpots() []*ParkingSpot {
	var out []*ParkingSpot
	for _, s := range f.Spots {
		if s.IsAvailable() {
			out = append(out, s)
		}
	}
	return out
}

// Availability counts free spots per type, indexed by SpotType.
type Availability [3]int

// String prints like Java's EnumMap: {SMALL=0, MEDIUM=1, LARGE=0}.
func (a Availability) String() string {
	parts := make([]string, 0, len(spotTypes))
	for _, t := range spotTypes {
		parts = append(parts, fmt.Sprintf("%v=%d", t, a[t]))
	}
	return "{" + strings.Join(parts, ", ") + "}"
}

func (f *ParkingFloor) GetAvailability() Availability {
	var a Availability
	for _, s := range f.AvailableSpots() {
		a[s.Type]++
	}
	return a
}

type TicketStatus int

const (
	Active TicketStatus = iota
	PaymentPending
	Closed
)

func (s TicketStatus) String() string {
	return [...]string{"ACTIVE", "PAYMENT_PENDING", "CLOSED"}[s]
}

type ParkingTicket struct {
	ID         string
	Vechicle   *Vechicle
	Spot       *ParkingSpot
	EntryTime  int64 // epoch millis
	Status     TicketStatus
	ParkingFee float64
}

type ParkingStratetgy interface {
	GetSlot(floors []*ParkingFloor, v *Vechicle) *ParkingSpot
}

type FirstAvailableStratetgy struct{}

func (FirstAvailableStratetgy) GetSlot(floors []*ParkingFloor, v *Vechicle) *ParkingSpot {
	for _, f := range floors {
		for _, s := range f.AvailableSpots() {
			if s.CanFit(v) {
				return s
			}
		}
	}
	return nil
}

type PricingStrategy interface {
	CalculateFee(t *ParkingTicket, exitTime int64) float64
}

type HourlyPricingStrategy struct{}

func (HourlyPricingStrategy) CalculateFee(t *ParkingTicket, exitTime int64) float64 {
	const hourMillis = 3600000
	elapsed := exitTime - t.EntryTime
	hours := (elapsed + hourMillis - 1) / hourMillis // ceil
	if hours < 1 {
		hours = 1
	}
	var rate float64
	switch t.Spot.Type {
	case Small:
		rate = 10
	case Medium:
		rate = 20
	default:
		rate = 40
	}
	return float64(hours) * rate
}

type PaymentService struct{}

func (PaymentService) Pay(t *ParkingTicket, amount float64) bool {
	fmt.Printf("Payment of %s received for ticket %s\n", javaDouble(amount), t.ID)
	return true
}

// javaDouble formats a float like Java's Double.toString for simple values (60 -> "60.0").
func javaDouble(f float64) string {
	s := strconv.FormatFloat(f, 'f', -1, 64)
	if !strings.Contains(s, ".") {
		s += ".0"
	}
	return s
}

var ErrNoSpot = errors.New("No parking spot available")

type ParkingLot struct {
	mu            sync.Mutex
	ID            string
	Floors        []*ParkingFloor
	EntryGates    []*EntryGate
	ExitGates     []*ExitGate
	activeTickets map[string]*ParkingTicket
	parking       ParkingStratetgy
	pricing       PricingStrategy
	payment       PaymentService
	ticketCounter int
}

func NewParkingLot(id string, ps ParkingStratetgy, pr PricingStrategy, pay PaymentService) *ParkingLot {
	return &ParkingLot{
		ID:            id,
		activeTickets: map[string]*ParkingTicket{},
		parking:       ps,
		pricing:       pr,
		payment:       pay,
	}
}

func (l *ParkingLot) ParkVechicle(v *Vechicle) (*ParkingTicket, error) {
	l.mu.Lock()
	defer l.mu.Unlock()
	spot := l.parking.GetSlot(l.Floors, v)
	if spot == nil || !spot.Park(v) {
		return nil, fmt.Errorf("%w for %s", ErrNoSpot, v.RegistrationNumber)
	}
	l.ticketCounter++
	t := &ParkingTicket{
		ID:        "T" + strconv.Itoa(l.ticketCounter),
		Vechicle:  v,
		Spot:      spot,
		EntryTime: time.Now().UnixMilli(),
		Status:    Active,
	}
	l.activeTickets[t.ID] = t
	return t, nil
}

func (l *ParkingLot) UnparkVechicle(t *ParkingTicket, exitTime int64) float64 {
	l.mu.Lock()
	defer l.mu.Unlock()
	t.ParkingFee = l.pricing.CalculateFee(t, exitTime)
	t.Status = PaymentPending
	l.payment.Pay(t, t.ParkingFee)
	t.Spot.Unpark()
	t.Status = Closed
	delete(l.activeTickets, t.ID)
	return t.ParkingFee
}

type EntryGate struct {
	ID         string
	ParkingLot *ParkingLot
}

func (g *EntryGate) Enter(v *Vechicle) (*ParkingTicket, error) {
	return g.ParkingLot.ParkVechicle(v)
}

type ExitGate struct {
	ID         string
	ParkingLot *ParkingLot
}

func (g *ExitGate) Exit(t *ParkingTicket, exitTime int64) float64 {
	return g.ParkingLot.UnparkVechicle(t, exitTime)
}

func mustEnter(g *EntryGate, v *Vechicle) *ParkingTicket {
	t, err := g.Enter(v)
	if err != nil {
		panic(err)
	}
	return t
}

func main() {
	lot := NewParkingLot("LOT-1", FirstAvailableStratetgy{}, HourlyPricingStrategy{}, PaymentService{})

	f1 := &ParkingFloor{ID: "F1", Spots: []*ParkingSpot{
		NewParkingSpot("F1-S1", Small),
		NewParkingSpot("F1-M1", Medium),
		NewParkingSpot("F1-L1", Large),
	}}
	f2 := &ParkingFloor{ID: "F2", Spots: []*ParkingSpot{
		NewParkingSpot("F2-M1", Medium),
		NewParkingSpot("F2-L1", Large),
	}}
	lot.Floors = append(lot.Floors, f1, f2)

	entry := &EntryGate{ID: "IN-1", ParkingLot: lot}
	exit := &ExitGate{ID: "OUT-1", ParkingLot: lot}
	lot.EntryGates = append(lot.EntryGates, entry)
	lot.ExitGates = append(lot.ExitGates, exit)

	bike := mustEnter(entry, &Vechicle{"BIKE-1", Bike})
	car1 := mustEnter(entry, &Vechicle{"CAR-1", Car})
	truck := mustEnter(entry, &Vechicle{"TRUCK-1", Truck})
	car2 := mustEnter(entry, &Vechicle{"CAR-2", Car})
	fmt.Printf("Bike -> %s, Car1 -> %s, Truck -> %s, Car2 -> %s\n",
		bike.Spot.ID, car1.Spot.ID, truck.Spot.ID, car2.Spot.ID)
	fmt.Println("F1 availability:", f1.GetAvailability())
	fmt.Println("F2 availability:", f2.GetAvailability())

	fee := exit.Exit(car1, car1.EntryTime+150*60*1000)
	fmt.Printf("Car1 fee: %s, ticket %v\n", javaDouble(fee), car1.Status)
	fmt.Println("F1 availability:", f1.GetAvailability())

	for _, id := range []string{"TRUCK-2", "TRUCK-3"} {
		if _, err := entry.Enter(&Vechicle{id, Truck}); err != nil {
			fmt.Println("Error:", err)
			break
		}
	}
}
