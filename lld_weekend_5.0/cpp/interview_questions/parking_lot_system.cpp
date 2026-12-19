// =====================================================================
// TOPIC: Parking lot system (LLD interview question).
// Multi-floor lot with different vehicle / spot types, entry and exit
// gates, a ticket per parking session, and pluggable ParkingStratetgy
// and PricingStrategy (Strategy pattern) plus a PaymentService.
// Original spellings (Vechicle, ParkingStratetgy) are kept on purpose.
//
// C++ note: floors OWN their spots via unique_ptr; tickets and
// strategies hold non-owning raw pointers to them. Vehicles and tickets
// are shared via shared_ptr. Java's synchronized becomes std::mutex +
// std::lock_guard (RAII). EnumMap maps to std::map keyed by an enum
// class (ordered by declaration), printed Java-style as {K=v, ...}.
// =====================================================================

#include <algorithm>
#include <chrono>
#include <cmath>
#include <iomanip>
#include <iostream>
#include <map>
#include <memory>
#include <mutex>
#include <sstream>
#include <stdexcept>
#include <string>
#include <utility>
#include <vector>

enum class VechicleType { BIKE, CAR, TRUCK };
enum class SpotType { SMALL, MEDIUM, LARGE };
enum class TicketStatus { ACTIVE, PAYMENT_PENDING, CLOSED };

static std::string toString(SpotType t) {
    switch (t) {
        case SpotType::SMALL: return "SMALL";
        case SpotType::MEDIUM: return "MEDIUM";
        default: return "LARGE";
    }
}

static std::string toString(TicketStatus s) {
    switch (s) {
        case TicketStatus::ACTIVE: return "ACTIVE";
        case TicketStatus::PAYMENT_PENDING: return "PAYMENT_PENDING";
        default: return "CLOSED";
    }
}

// Java prints doubles like 60.0 (always at least one decimal).
static std::string toString(double d) {
    std::ostringstream os;
    if (d == std::floor(d)) os << std::fixed << std::setprecision(1) << d;
    else os << d;
    return os.str();
}

static std::string toString(const std::map<SpotType, int>& m) {
    std::string s = "{";
    bool first = true;
    for (const auto& kv : m) {
        if (!first) s += ", ";
        first = false;
        s += toString(kv.first) + "=" + std::to_string(kv.second);
    }
    return s + "}";
}

static long long nowMillis() {
    using namespace std::chrono;
    return duration_cast<milliseconds>(system_clock::now().time_since_epoch()).count();
}

struct Vechicle {
    std::string registrationNumber;
    VechicleType type;
    Vechicle(std::string reg, VechicleType t) : registrationNumber(std::move(reg)), type(t) {}
};

class ParkingSpot {
    mutable std::mutex mtx_;

public:
    std::string id;
    SpotType type;
    bool isFree = true;
    std::shared_ptr<Vechicle> vechicle;

    ParkingSpot(std::string i, SpotType t) : id(std::move(i)), type(t) {}

    bool canFit(const Vechicle& v) const {
        switch (v.type) {
            case VechicleType::BIKE: return true;
            case VechicleType::CAR: return type != SpotType::SMALL;
            default: return type == SpotType::LARGE;
        }
    }

    bool park(std::shared_ptr<Vechicle> v) {
        std::lock_guard<std::mutex> lock(mtx_);
        if (!isFree || !canFit(*v)) return false;
        vechicle = std::move(v);
        isFree = false;
        return true;
    }

    void unpark() {
        std::lock_guard<std::mutex> lock(mtx_);
        vechicle.reset();
        isFree = true;
    }

    bool isAvailable() const {
        std::lock_guard<std::mutex> lock(mtx_);
        return isFree;
    }
};

class ParkingFloor {
public:
    std::string id;
    std::vector<std::unique_ptr<ParkingSpot>> spots;

    explicit ParkingFloor(std::string i) : id(std::move(i)) {}

    std::vector<ParkingSpot*> getAvailableSpots() const {
        std::vector<ParkingSpot*> available;
        for (const auto& spot : spots) {
            if (spot->isAvailable()) available.push_back(spot.get());
        }
        return available;
    }

    std::map<SpotType, int> getAvailability() const {
        std::map<SpotType, int> availability;
        for (SpotType t : {SpotType::SMALL, SpotType::MEDIUM, SpotType::LARGE}) availability[t] = 0;
        for (ParkingSpot* spot : getAvailableSpots()) availability[spot->type]++;
        return availability;
    }
};

struct ParkingTicket {
    std::string id;
    std::shared_ptr<Vechicle> vechicle;
    ParkingSpot* spot;  // non-owning; the floor owns the spot
    long long entryTime;
    TicketStatus status = TicketStatus::ACTIVE;
    double parkingFee = 0;

    ParkingTicket(std::string i, std::shared_ptr<Vechicle> v, ParkingSpot* s, long long entry)
        : id(std::move(i)), vechicle(std::move(v)), spot(s), entryTime(entry) {}
};

class ParkingStratetgy {
public:
    virtual ~ParkingStratetgy() = default;
    virtual ParkingSpot* getSlot(const std::vector<ParkingFloor*>& floors, const Vechicle& vechicle) = 0;
};

class FirstAvailableStratetgy : public ParkingStratetgy {
public:
    ParkingSpot* getSlot(const std::vector<ParkingFloor*>& floors, const Vechicle& vechicle) override {
        for (ParkingFloor* floor : floors) {
            for (ParkingSpot* spot : floor->getAvailableSpots()) {
                if (spot->canFit(vechicle)) return spot;
            }
        }
        return nullptr;
    }
};

class PricingStrategy {
public:
    virtual ~PricingStrategy() = default;
    virtual double calculateFee(const ParkingTicket& ticket, long long exitTime) = 0;
};

class HourlyPricingStrategy : public PricingStrategy {
public:
    double calculateFee(const ParkingTicket& ticket, long long exitTime) override {
        long long hours = std::max<long long>(
            1, static_cast<long long>(std::ceil((exitTime - ticket.entryTime) / 3600000.0)));
        double rate;
        switch (ticket.spot->type) {
            case SpotType::SMALL: rate = 10; break;
            case SpotType::MEDIUM: rate = 20; break;
            default: rate = 40;
        }
        return hours * rate;
    }
};

class PaymentService {
public:
    bool pay(const ParkingTicket& ticket, double amount) {
        std::cout << "Payment of " << toString(amount) << " received for ticket " << ticket.id << "\n";
        return true;
    }
};

class EntryGate;
class ExitGate;

class ParkingLot {
    std::mutex mtx_;
    int ticketCounter_ = 0;

public:
    std::string id;
    std::vector<ParkingFloor*> floors;  // non-owning: floors live in the caller
    std::vector<EntryGate*> entryGates;
    std::vector<ExitGate*> exitGates;
    std::map<std::string, std::shared_ptr<ParkingTicket>> activeTickets;

    std::unique_ptr<ParkingStratetgy> parkingStratetgy;
    std::unique_ptr<PricingStrategy> pricingStrategy;
    std::unique_ptr<PaymentService> paymentService;

    ParkingLot(std::string i, std::unique_ptr<ParkingStratetgy> ps,
               std::unique_ptr<PricingStrategy> pr, std::unique_ptr<PaymentService> pay)
        : id(std::move(i)), parkingStratetgy(std::move(ps)), pricingStrategy(std::move(pr)),
          paymentService(std::move(pay)) {}

    std::shared_ptr<ParkingTicket> parkVechicle(const std::shared_ptr<Vechicle>& vechicle) {
        std::lock_guard<std::mutex> lock(mtx_);
        ParkingSpot* spot = parkingStratetgy->getSlot(floors, *vechicle);
        if (spot == nullptr || !spot->park(vechicle)) {
            throw std::logic_error("No parking spot available for " + vechicle->registrationNumber);
        }
        auto ticket = std::make_shared<ParkingTicket>("T" + std::to_string(++ticketCounter_),
                                                      vechicle, spot, nowMillis());
        activeTickets[ticket->id] = ticket;
        return ticket;
    }

    double unparkVechicle(const std::shared_ptr<ParkingTicket>& ticket, long long exitTime) {
        std::lock_guard<std::mutex> lock(mtx_);
        ticket->parkingFee = pricingStrategy->calculateFee(*ticket, exitTime);
        ticket->status = TicketStatus::PAYMENT_PENDING;
        paymentService->pay(*ticket, ticket->parkingFee);
        ticket->spot->unpark();
        ticket->status = TicketStatus::CLOSED;
        activeTickets.erase(ticket->id);
        return ticket->parkingFee;
    }
};

class EntryGate {
public:
    std::string id;
    ParkingLot& parkingLot;

    EntryGate(std::string i, ParkingLot& lot) : id(std::move(i)), parkingLot(lot) {}

    std::shared_ptr<ParkingTicket> enter(const std::shared_ptr<Vechicle>& vechicle) {
        return parkingLot.parkVechicle(vechicle);
    }
};

class ExitGate {
public:
    std::string id;
    ParkingLot& parkingLot;

    ExitGate(std::string i, ParkingLot& lot) : id(std::move(i)), parkingLot(lot) {}

    double exit(const std::shared_ptr<ParkingTicket>& ticket, long long exitTime) {
        return parkingLot.unparkVechicle(ticket, exitTime);
    }
};

static std::shared_ptr<Vechicle> vehicle(const std::string& reg, VechicleType t) {
    return std::make_shared<Vechicle>(reg, t);
}

int main() {
    ParkingLot lot("LOT-1", std::make_unique<FirstAvailableStratetgy>(),
                   std::make_unique<HourlyPricingStrategy>(), std::make_unique<PaymentService>());

    ParkingFloor f1("F1");
    f1.spots.push_back(std::make_unique<ParkingSpot>("F1-S1", SpotType::SMALL));
    f1.spots.push_back(std::make_unique<ParkingSpot>("F1-M1", SpotType::MEDIUM));
    f1.spots.push_back(std::make_unique<ParkingSpot>("F1-L1", SpotType::LARGE));
    ParkingFloor f2("F2");
    f2.spots.push_back(std::make_unique<ParkingSpot>("F2-M1", SpotType::MEDIUM));
    f2.spots.push_back(std::make_unique<ParkingSpot>("F2-L1", SpotType::LARGE));
    lot.floors.push_back(&f1);
    lot.floors.push_back(&f2);

    EntryGate entry("IN-1", lot);
    ExitGate exit("OUT-1", lot);
    lot.entryGates.push_back(&entry);
    lot.exitGates.push_back(&exit);

    auto bike = entry.enter(vehicle("BIKE-1", VechicleType::BIKE));
    auto car1 = entry.enter(vehicle("CAR-1", VechicleType::CAR));
    auto truck = entry.enter(vehicle("TRUCK-1", VechicleType::TRUCK));
    auto car2 = entry.enter(vehicle("CAR-2", VechicleType::CAR));
    std::cout << "Bike -> " << bike->spot->id << ", Car1 -> " << car1->spot->id
              << ", Truck -> " << truck->spot->id << ", Car2 -> " << car2->spot->id << "\n";
    std::cout << "F1 availability: " << toString(f1.getAvailability()) << "\n";
    std::cout << "F2 availability: " << toString(f2.getAvailability()) << "\n";

    double fee = exit.exit(car1, car1->entryTime + 150LL * 60 * 1000);
    std::cout << "Car1 fee: " << toString(fee) << ", ticket " << toString(car1->status) << "\n";
    std::cout << "F1 availability: " << toString(f1.getAvailability()) << "\n";

    try {
        entry.enter(vehicle("TRUCK-2", VechicleType::TRUCK));
        entry.enter(vehicle("TRUCK-3", VechicleType::TRUCK));
    } catch (const std::logic_error& e) {
        std::cout << "Error: " << e.what() << "\n";
    }
    return 0;
}
