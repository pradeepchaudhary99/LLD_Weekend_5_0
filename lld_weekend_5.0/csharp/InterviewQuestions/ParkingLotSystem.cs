// =====================================================================
// TOPIC: Parking lot system (LLD interview question).
// Multi-floor lot with typed spots, entry/exit gates, tickets, and
// pluggable parking / pricing strategies (Strategy pattern). Spot
// assignment is guarded by locks for thread safety.
//
// C# note: Java's EnumMap maps to a SortedDictionary keyed by the enum;
// names keep the original spelling (Vechicle, ParkingStratetgy).
// =====================================================================

using System;
using System.Collections.Generic;

namespace LldWeekend.ParkingLotSystem
{
    public enum VechicleType { BIKE, CAR, TRUCK }

    public class Vechicle
    {
        public string RegistrationNumber { get; }
        public VechicleType Type { get; }

        public Vechicle(string registrationNumber, VechicleType type)
        {
            RegistrationNumber = registrationNumber;
            Type = type;
        }
    }

    public enum SpotType { SMALL, MEDIUM, LARGE }

    public class ParkingSpot
    {
        private readonly object _sync = new();
        private bool _isFree = true;
        private Vechicle _vechicle;

        public string Id { get; }
        public SpotType Type { get; }

        public ParkingSpot(string id, SpotType type)
        {
            Id = id;
            Type = type;
        }

        public bool Park(Vechicle vechicle)
        {
            lock (_sync)
            {
                if (!_isFree || !CanFit(vechicle)) return false;
                _vechicle = vechicle;
                _isFree = false;
                return true;
            }
        }

        public void Unpark()
        {
            lock (_sync)
            {
                _vechicle = null;
                _isFree = true;
            }
        }

        public bool IsAvailable()
        {
            lock (_sync) { return _isFree; }
        }

        public bool CanFit(Vechicle vechicle)
        {
            switch (vechicle.Type)
            {
                case VechicleType.BIKE: return true;
                case VechicleType.CAR: return Type != SpotType.SMALL;
                default: return Type == SpotType.LARGE;
            }
        }
    }

    public class ParkingFloor
    {
        public string Id { get; }
        public List<ParkingSpot> Spots { get; } = new();

        public ParkingFloor(string id)
        {
            Id = id;
        }

        public List<ParkingSpot> GetAvailableSpots()
        {
            var available = new List<ParkingSpot>();
            foreach (var spot in Spots)
            {
                if (spot.IsAvailable()) available.Add(spot);
            }
            return available;
        }

        public SortedDictionary<SpotType, int> GetAvailability()
        {
            var availability = new SortedDictionary<SpotType, int>();
            foreach (SpotType type in Enum.GetValues(typeof(SpotType)))
                availability[type] = 0;
            foreach (var spot in GetAvailableSpots())
                availability[spot.Type] = availability[spot.Type] + 1;
            return availability;
        }
    }

    public enum TicketStatus { ACTIVE, PAYMENT_PENDING, CLOSED }

    public class ParkingTicket
    {
        public string Id { get; }
        public Vechicle Vechicle { get; }
        public ParkingSpot Spot { get; }
        public long EntryTime { get; }
        public TicketStatus Status { get; set; }
        public double ParkingFee { get; set; }

        public ParkingTicket(string id, Vechicle vechicle, ParkingSpot spot, long entryTime)
        {
            Id = id;
            Vechicle = vechicle;
            Spot = spot;
            EntryTime = entryTime;
            Status = TicketStatus.ACTIVE;
        }
    }

    public interface IParkingStratetgy
    {
        ParkingSpot GetSlot(List<ParkingFloor> floors, Vechicle vechicle);
    }

    public class FirstAvailableStratetgy : IParkingStratetgy
    {
        public ParkingSpot GetSlot(List<ParkingFloor> floors, Vechicle vechicle)
        {
            foreach (var floor in floors)
            {
                foreach (var spot in floor.GetAvailableSpots())
                {
                    if (spot.CanFit(vechicle)) return spot;
                }
            }
            return null;
        }
    }

    public interface IPricingStrategy
    {
        double CalculateFee(ParkingTicket ticket, long exitTime);
    }

    public class HourlyPricingStrategy : IPricingStrategy
    {
        public double CalculateFee(ParkingTicket ticket, long exitTime)
        {
            long hours = Math.Max(1L, (long)Math.Ceiling((exitTime - ticket.EntryTime) / 3600000.0));
            double rate;
            switch (ticket.Spot.Type)
            {
                case SpotType.SMALL: rate = 10; break;
                case SpotType.MEDIUM: rate = 20; break;
                default: rate = 40; break;
            }
            return hours * rate;
        }
    }

    public class PaymentService
    {
        public bool Pay(ParkingTicket ticket, double amount)
        {
            Console.WriteLine("Payment of " + Program.FmtDouble(amount) + " received for ticket " + ticket.Id);
            return true;
        }
    }

    public class ParkingLot
    {
        private readonly object _sync = new();
        private int _ticketCounter = 0;

        public string Id { get; }
        public List<ParkingFloor> Floors { get; } = new();
        public List<EntryGate> EntryGates { get; } = new();
        public List<ExitGate> ExitGates { get; } = new();
        public Dictionary<string, ParkingTicket> ActiveTickets { get; } = new();

        private readonly IParkingStratetgy _parkingStratetgy;
        private readonly IPricingStrategy _pricingStrategy;
        private readonly PaymentService _paymentService;

        public ParkingLot(string id, IParkingStratetgy parkingStratetgy, IPricingStrategy pricingStrategy, PaymentService paymentService)
        {
            Id = id;
            _parkingStratetgy = parkingStratetgy;
            _pricingStrategy = pricingStrategy;
            _paymentService = paymentService;
        }

        public ParkingTicket ParkVechicle(Vechicle vechicle)
        {
            lock (_sync)
            {
                var spot = _parkingStratetgy.GetSlot(Floors, vechicle);
                if (spot == null || !spot.Park(vechicle))
                    throw new InvalidOperationException("No parking spot available for " + vechicle.RegistrationNumber);
                var ticket = new ParkingTicket("T" + (++_ticketCounter), vechicle, spot,
                    DateTimeOffset.UtcNow.ToUnixTimeMilliseconds());
                ActiveTickets[ticket.Id] = ticket;
                return ticket;
            }
        }

        public double UnparkVechicle(ParkingTicket ticket, long exitTime)
        {
            lock (_sync)
            {
                ticket.ParkingFee = _pricingStrategy.CalculateFee(ticket, exitTime);
                ticket.Status = TicketStatus.PAYMENT_PENDING;
                _paymentService.Pay(ticket, ticket.ParkingFee);
                ticket.Spot.Unpark();
                ticket.Status = TicketStatus.CLOSED;
                ActiveTickets.Remove(ticket.Id);
                return ticket.ParkingFee;
            }
        }
    }

    public class EntryGate
    {
        public string Id { get; }
        private readonly ParkingLot _parkingLot;

        public EntryGate(string id, ParkingLot parkingLot)
        {
            Id = id;
            _parkingLot = parkingLot;
        }

        public ParkingTicket Enter(Vechicle vechicle) => _parkingLot.ParkVechicle(vechicle);
    }

    public class ExitGate
    {
        public string Id { get; }
        private readonly ParkingLot _parkingLot;

        public ExitGate(string id, ParkingLot parkingLot)
        {
            Id = id;
            _parkingLot = parkingLot;
        }

        public double Exit(ParkingTicket ticket, long exitTime) => _parkingLot.UnparkVechicle(ticket, exitTime);
    }

    public static class Program
    {
        // Java-style double toString: 60.0 (not 60)
        public static string FmtDouble(double d) =>
            d == Math.Floor(d)
                ? d.ToString("0.0", System.Globalization.CultureInfo.InvariantCulture)
                : d.ToString(System.Globalization.CultureInfo.InvariantCulture);

        // Java-style Map.toString(): {SMALL=0, MEDIUM=1}
        private static string Fmt(SortedDictionary<SpotType, int> map)
        {
            var parts = new List<string>();
            foreach (var kv in map) parts.Add(kv.Key + "=" + kv.Value);
            return "{" + string.Join(", ", parts) + "}";
        }

        public static void Main()
        {
            var lot = new ParkingLot("LOT-1", new FirstAvailableStratetgy(), new HourlyPricingStrategy(), new PaymentService());

            var f1 = new ParkingFloor("F1");
            f1.Spots.Add(new ParkingSpot("F1-S1", SpotType.SMALL));
            f1.Spots.Add(new ParkingSpot("F1-M1", SpotType.MEDIUM));
            f1.Spots.Add(new ParkingSpot("F1-L1", SpotType.LARGE));
            var f2 = new ParkingFloor("F2");
            f2.Spots.Add(new ParkingSpot("F2-M1", SpotType.MEDIUM));
            f2.Spots.Add(new ParkingSpot("F2-L1", SpotType.LARGE));
            lot.Floors.Add(f1);
            lot.Floors.Add(f2);

            var entry = new EntryGate("IN-1", lot);
            var exit = new ExitGate("OUT-1", lot);
            lot.EntryGates.Add(entry);
            lot.ExitGates.Add(exit);

            var bike = entry.Enter(new Vechicle("BIKE-1", VechicleType.BIKE));
            var car1 = entry.Enter(new Vechicle("CAR-1", VechicleType.CAR));
            var truck = entry.Enter(new Vechicle("TRUCK-1", VechicleType.TRUCK));
            var car2 = entry.Enter(new Vechicle("CAR-2", VechicleType.CAR));
            Console.WriteLine("Bike -> " + bike.Spot.Id + ", Car1 -> " + car1.Spot.Id + ", Truck -> " + truck.Spot.Id + ", Car2 -> " + car2.Spot.Id);
            Console.WriteLine("F1 availability: " + Fmt(f1.GetAvailability()));
            Console.WriteLine("F2 availability: " + Fmt(f2.GetAvailability()));

            double fee = exit.Exit(car1, car1.EntryTime + 150 * 60 * 1000L);
            Console.WriteLine("Car1 fee: " + FmtDouble(fee) + ", ticket " + car1.Status);
            Console.WriteLine("F1 availability: " + Fmt(f1.GetAvailability()));

            try
            {
                entry.Enter(new Vechicle("TRUCK-2", VechicleType.TRUCK));
                entry.Enter(new Vechicle("TRUCK-3", VechicleType.TRUCK));
            }
            catch (InvalidOperationException e)
            {
                Console.WriteLine("Error: " + e.Message);
            }
        }
    }
}
