// =====================================================================
// TOPIC: Elevator system (LLD interview question).
// Multiple elevators, requests from any floor, destination selection
// inside the car, and a pluggable SchedulingStrategy (Strategy pattern)
// that assigns a request to an elevator. Each elevator keeps two sorted
// stop sets (up / down) and moves UP, DOWN or stays IDLE, opening and
// closing its door at every stop.
//
// C++ note: Java's synchronized methods become a std::mutex guarded by
// std::lock_guard (RAII). TreeSet maps to std::set; set::erase(key)
// returns the number removed, replacing TreeSet.remove(). The system
// owns elevators through unique_ptr; strategies only borrow raw
// pointers. Enums are enum class with a toString helper.
// =====================================================================

#include <cstdlib>
#include <iostream>
#include <memory>
#include <mutex>
#include <set>
#include <string>
#include <utility>
#include <vector>

enum class Direction { UP, DOWN, IDLE };
enum class DoorState { OPEN, CLOSED };

std::string toString(Direction d) {
    switch (d) {
        case Direction::UP: return "UP";
        case Direction::DOWN: return "DOWN";
        default: return "IDLE";
    }
}

std::string toString(DoorState s) { return s == DoorState::OPEN ? "OPEN" : "CLOSED"; }

struct Request {
    int floor;
    Direction direction;
    Request(int f, Direction d) : floor(f), direction(d) {}
};

class Door {
    DoorState state_ = DoorState::CLOSED;

public:
    void open() {
        state_ = DoorState::OPEN;
        std::cout << "  Door " << toString(state_) << "\n";
    }
    void close() {
        state_ = DoorState::CLOSED;
        std::cout << "  Door " << toString(state_) << "\n";
    }
};

class Elevator {
    int id_;
    int currentFloor_;
    Direction direction_ = Direction::IDLE;
    Door door_;
    std::set<int> upStops_;    // increasing order
    std::set<int> downStops_;  // read from the top when going down
    std::mutex mtx_;

    // Callers must already hold mtx_ (std::mutex is not recursive).
    void moveLocked() {
        currentFloor_ += (direction_ == Direction::UP) ? 1 : -1;
        std::cout << "Elevator " << id_ << " moving " << toString(direction_)
                  << " to floor " << currentFloor_ << "\n";
    }

    void stopLocked() {
        std::cout << "Elevator " << id_ << " stopped at floor " << currentFloor_ << "\n";
        door_.open();
        door_.close();
    }

public:
    Elevator(int id, int currentFloor) : id_(id), currentFloor_(currentFloor) {}

    int getId() const { return id_; }
    int getCurrentFloor() const { return currentFloor_; }

    void addRequest(const Request& request) {
        std::lock_guard<std::mutex> lock(mtx_);
        if (request.floor > currentFloor_) {
            upStops_.insert(request.floor);
        } else if (request.floor < currentFloor_) {
            downStops_.insert(request.floor);
        } else {
            stopLocked();
        }
    }

    void move() {
        std::lock_guard<std::mutex> lock(mtx_);
        moveLocked();
    }

    void stop() {
        std::lock_guard<std::mutex> lock(mtx_);
        stopLocked();
    }

    void processNextRequest() {
        std::lock_guard<std::mutex> lock(mtx_);
        if (direction_ == Direction::IDLE) {
            if (!upStops_.empty()) direction_ = Direction::UP;
            else if (!downStops_.empty()) direction_ = Direction::DOWN;
            else return;
        }

        if (direction_ == Direction::UP) {
            if (upStops_.empty()) {
                direction_ = downStops_.empty() ? Direction::IDLE : Direction::DOWN;
                return;
            }
            moveLocked();
            if (upStops_.erase(currentFloor_) > 0) stopLocked();
        } else {
            if (downStops_.empty()) {
                direction_ = upStops_.empty() ? Direction::IDLE : Direction::UP;
                return;
            }
            moveLocked();
            if (downStops_.erase(currentFloor_) > 0) stopLocked();
        }

        if (upStops_.empty() && downStops_.empty()) {
            direction_ = Direction::IDLE;
            std::cout << "Elevator " << id_ << " is IDLE at floor " << currentFloor_ << "\n";
        }
    }
};

using ElevatorList = std::vector<std::unique_ptr<Elevator>>;

class SchedulingStrategy {
public:
    virtual ~SchedulingStrategy() = default;
    virtual Elevator* selectElevator(const ElevatorList& elevators, const Request& request) = 0;
};

class NearestElevatorStrategy : public SchedulingStrategy {
public:
    Elevator* selectElevator(const ElevatorList& elevators, const Request& request) override {
        Elevator* best = nullptr;
        for (const auto& e : elevators) {
            if (best == nullptr ||
                std::abs(e->getCurrentFloor() - request.floor) <
                    std::abs(best->getCurrentFloor() - request.floor)) {
                best = e.get();
            }
        }
        return best;
    }
};

class ElevatorSystem {
    ElevatorList elevators_;
    std::unique_ptr<SchedulingStrategy> strategy_;

public:
    ElevatorSystem(ElevatorList elevators, std::unique_ptr<SchedulingStrategy> strategy)
        : elevators_(std::move(elevators)), strategy_(std::move(strategy)) {}

    void requestElevator(int floor, Direction direction) {
        Request request(floor, direction);
        Elevator* elevator = strategy_->selectElevator(elevators_, request);
        std::cout << "Request at floor " << floor << " " << toString(direction)
                  << " -> Elevator " << elevator->getId() << "\n";
        elevator->addRequest(request);
    }

    void selectDestination(int elevatorId, int floor) {
        Elevator& elevator = *elevators_.at(elevatorId);
        std::cout << "Elevator " << elevatorId << " destination selected: floor " << floor << "\n";
        elevator.addRequest(Request(floor, Direction::IDLE));
    }

    void step() {
        for (auto& e : elevators_) e->processNextRequest();
    }
};

int main() {
    ElevatorList elevators;
    elevators.push_back(std::make_unique<Elevator>(0, 0));
    elevators.push_back(std::make_unique<Elevator>(1, 10));
    ElevatorSystem system(std::move(elevators), std::make_unique<NearestElevatorStrategy>());

    system.requestElevator(3, Direction::UP);
    system.requestElevator(8, Direction::DOWN);
    system.selectDestination(0, 5);
    system.selectDestination(1, 6);

    for (int i = 0; i < 12; i++) system.step();
    return 0;
}
