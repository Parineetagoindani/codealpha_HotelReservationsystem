import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;


public class HotelReservationsystem {

    /* ====================== Domain Classes ====================== */

    enum RoomCategory { STANDARD, DELUXE, SUITE }

    static class Room implements Serializable {
        int roomNumber;
        RoomCategory category;
        double pricePerNight;
        boolean isBooked;

        Room(int number, RoomCategory cat, double price) {
            this.roomNumber = number;
            this.category = cat;
            this.pricePerNight = price;
            this.isBooked = false;
        }

        @Override
        public String toString() {
            return String.format("Room %d [%s] - $%.2f/night - %s",
                    roomNumber, category, pricePerNight, (isBooked ? "Booked" : "Available"));
        }
    }

    static class Reservation implements Serializable {
        int reservationId;
        String guestName;
        Room room;
        int nights;
        double totalPrice;
        LocalDateTime dateTime;

        Reservation(int id, String guestName, Room room, int nights) {
            this.reservationId = id;
            this.guestName = guestName;
            this.room = room;
            this.nights = nights;
            this.totalPrice = room.pricePerNight * nights;
            this.dateTime = LocalDateTime.now();
        }

        @Override
        public String toString() {
            return String.format("Reservation #%d | Guest: %s | %s | Nights: %d | Total: $%.2f | %s",
                    reservationId, guestName, room.toString(), nights, totalPrice,
                    dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        }
    }

    static class Hotel implements Serializable {
        List<Room> rooms = new ArrayList<>();
        Map<Integer, Reservation> reservations = new HashMap<>();
        private int nextResId = 1;

        public void addRoom(Room r) {
            rooms.add(r);
        }

        public List<Room> searchAvailable(RoomCategory cat) {
            List<Room> res = new ArrayList<>();
            for (Room r : rooms) {
                if (!r.isBooked && (cat == null || r.category == cat)) {
                    res.add(r);
                }
            }
            return res;
        }

        public Reservation bookRoom(String guest, int roomNumber, int nights) {
            for (Room r : rooms) {
                if (r.roomNumber == roomNumber && !r.isBooked) {
                    r.isBooked = true;
                    Reservation res = new Reservation(nextResId++, guest, r, nights);
                    reservations.put(res.reservationId, res);
                    return res;
                }
            }
            throw new IllegalArgumentException("Room not available.");
        }

        public Reservation cancelReservation(int resId) {
            Reservation res = reservations.remove(resId);
            if (res != null) {
                res.room.isBooked = false;
            }
            return res;
        }

        public Collection<Reservation> getAllReservations() {
            return reservations.values();
        }
    }

    /* ====================== Persistence ====================== */

    static class Storage {
        public static void save(String file, Hotel h) throws IOException {
            try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(file))) {
                oos.writeObject(h);
            }
        }

        public static Hotel load(String file) throws IOException, ClassNotFoundException {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                return (Hotel) ois.readObject();
            }
        }
    }

    /* ====================== UI / Application ====================== */

    private static final Scanner in = new Scanner(System.in);
    private static Hotel hotel = defaultHotel();
    private static final String SAVE_FILE = "hotelData.dat";

    private static Hotel defaultHotel() {
        Hotel h = new Hotel();
        h.addRoom(new Room(101, RoomCategory.STANDARD, 100));
        h.addRoom(new Room(102, RoomCategory.STANDARD, 120));
        h.addRoom(new Room(201, RoomCategory.DELUXE, 180));
        h.addRoom(new Room(202, RoomCategory.DELUXE, 200));
        h.addRoom(new Room(301, RoomCategory.SUITE, 300));
        return h;
    }

    private static void run() {
        System.out.println("=== Hotel Reservation System ===");

        boolean running = true;
        while (running) {
            System.out.println("\nMenu: [1] Search Rooms [2] Book Room [3] Cancel Booking [4] View Reservations [5] Save [6] Load [0] Exit");
            System.out.print("Choose: ");
            String choice = in.nextLine().trim();

            try {
                switch (choice) {
                    case "1": searchRooms(); break;
                    case "2": bookRoomFlow(); break;
                    case "3": cancelBookingFlow(); break;
                    case "4": viewReservations(); break;
                    case "5": saveFlow(); break;
                    case "6": loadFlow(); break;
                    case "0": running = false; break;
                    default: System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("⚠️ " + e.getMessage());
            }
        }
        System.out.println("Goodbye!");
    }

    private static void searchRooms() {
        System.out.print("Search by category (STANDARD/DELUXE/SUITE or leave blank for all): ");
        String input = in.nextLine().trim().toUpperCase();
        RoomCategory cat = null;
        if (!input.isEmpty()) cat = RoomCategory.valueOf(input);

        List<Room> available = hotel.searchAvailable(cat);
        if (available.isEmpty()) {
            System.out.println("No rooms available.");
        } else {
            System.out.println("Available rooms:");
            for (Room r : available) {
                System.out.println("  " + r);
            }
        }
    }

    private static void bookRoomFlow() {
        System.out.print("Guest name: ");
        String name = in.nextLine();
        System.out.print("Enter room number: ");
        int roomNo = Integer.parseInt(in.nextLine());
        System.out.print("Nights: ");
        int nights = Integer.parseInt(in.nextLine());

        Reservation res = hotel.bookRoom(name, roomNo, nights);
        System.out.println("Reservation created:");
        System.out.println(res);

        simulatePayment(res.totalPrice);
    }

    private static void cancelBookingFlow() {
        System.out.print("Reservation ID to cancel: ");
        int id = Integer.parseInt(in.nextLine());
        Reservation res = hotel.cancelReservation(id);
        if (res != null) {
            System.out.println("Cancelled: " + res);
        } else {
            System.out.println("Reservation not found.");
        }
    }

    private static void viewReservations() {
        System.out.println("\n--- All Reservations ---");
        for (Reservation r : hotel.getAllReservations()) {
            System.out.println(r);
        }
    }

    private static void saveFlow() throws IOException {
        Storage.save(SAVE_FILE, hotel);
        System.out.println("💾 Data saved.");
    }

    private static void loadFlow() throws IOException, ClassNotFoundException {
        hotel = Storage.load(SAVE_FILE);
        System.out.println("📂 Data loaded.");
    }

    private static void simulatePayment(double amount) {
        System.out.printf("Processing payment of $%.2f ...", amount);
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        System.out.println(" ✅ Payment successful.");
    }

    public static void main(String[] args) {
        run();
    }
}
