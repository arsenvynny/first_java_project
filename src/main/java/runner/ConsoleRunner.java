package runner;

import domain.*;
import lombok.RequiredArgsConstructor;
import manager.RepairOrderManager;
import org.springframework.boot.CommandLineRunner;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import service.*;

import java.math.BigDecimal;
import java.util.*;

@Component
@RequiredArgsConstructor
public class ConsoleRunner implements CommandLineRunner {

    private final ClientService clientService;
    private final CarService carService;
    private final MechanicService mechanicService;
    private final WorkService workService;
    private final RepairOrderManager repairOrderManager;
    private final OrderService orderService;

    @Override
    public void run(String... args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n1 - Create client");
            System.out.println("2 - Create car");
            System.out.println("3 - Create mechanic");
            System.out.println("4 - Create work");
            System.out.println("5 - Create repair order");
            System.out.println("6 - Add work to repair order");
            System.out.println("7 - Diagnose repair order");
            System.out.println("8 - Demonstrate optimistic locking conflict");
            System.out.println("9 - Exit");

            if (!scanner.hasNextLine()) {
                return;
            }

            switch (scanner.nextLine().trim()) {
                case "1" -> runAction(() -> createClient(scanner));
                case "2" -> runAction(() -> createCar(scanner));
                case "3" -> runAction(() -> createMechanic(scanner));
                case "4" -> runAction(() -> createWork(scanner));
                case "5" -> runAction(() -> createOrder(scanner));
                case "6" -> runAction(() -> addWorkToOrder(scanner));
                case "7" -> runAction(() -> diagnoseOrder(scanner));
                case "8" -> runAction(this::demonstrateOptimisticLocking);
                case "9" -> {
                    return;
                }
                default -> System.out.println("Invalid option. Please choose a number from 1 to 9.");
            }
        }
    }

    private void createClient(Scanner scanner) {
        Client client = new Client();
        client.setName(readText(scanner, "Client name: "));
        client.setSurName(readText(scanner, "Client surname: "));

        Client created = clientService.create(client);
        System.out.println("Created client #" + created.getId());
    }

    private void createCar(Scanner scanner) {
        Client owner = selectItem(scanner, "client", clientService.findAll(),
                Client::getFullName);
        if (owner == null) {
            return;
        }

        Car car = new Car();
        car.setMark(readText(scanner, "Car make: "));
        car.setModel(readText(scanner, "Car model: "));
        car.setYear(readInt(scanner, "Car year: "));
        car.setVinCode(readText(scanner, "17-character VIN: "));

        Car created = repairOrderManager.createCar(car, owner.getId());
        System.out.println("Created car #" + created.getId());
    }

    private void createMechanic(Scanner scanner) {
        System.out.println("Specializations: " + Arrays.toString(Specialization.values()));
        Mechanic mechanic = new Mechanic();
        mechanic.setName(readText(scanner, "Mechanic name: "));
        mechanic.setSpecializationList(List.of(
                readEnum(scanner, "Specialization: ", Specialization.class)));

        Mechanic created = mechanicService.create(mechanic);
        System.out.println("Created mechanic #" + created.getId());
    }

    private void createWork(Scanner scanner) {
        System.out.println("Specializations: " + Arrays.toString(Specialization.values()));
        Work work = new Work();
        work.setDescription(readText(scanner, "Work description: "));
        work.setWorkCost(readBigDecimal(scanner, "Work cost: "));
        work.setAutoPartsCost(readBigDecimal(scanner, "Auto parts cost: "));
        work.setSpecialization(readEnum(scanner, "Specialization: ", Specialization.class));

        Work created = workService.create(work);
        System.out.println("Created work #" + created.getId());
    }

    private void createOrder(Scanner scanner) {
        Car car = selectItem(scanner, "car", carService.findAll(),
                candidate -> candidate.getMark() + " " + candidate.getModel()
                        + " (" + candidate.getVinCode() + ")");
        if (car == null) {
            return;
        }
        System.out.println("Priorities: " + Arrays.toString(Priority.values()));
        Priority priority = readEnum(scanner, "Priority: ", Priority.class);

        Order created = repairOrderManager.createOrder(car.getId(), priority);
        System.out.println("Created repair order #" + created.getId()
                + " (an order-created event was saved too)");
    }

    private void addWorkToOrder(Scanner scanner) {
        Order order = selectItem(scanner, "repair order", orderService.findAll(),
                candidate -> "status " + candidate.getStatus());
        if (order == null) {
            return;
        }

        System.out.println("Specializations: " + Arrays.toString(Specialization.values()));
        Work work = new Work();
        work.setDescription(readText(scanner, "Work description: "));
        work.setWorkCost(readBigDecimal(scanner, "Work cost: "));
        work.setAutoPartsCost(readBigDecimal(scanner, "Auto parts cost: "));
        work.setSpecialization(readEnum(scanner, "Specialization: ", Specialization.class));

        repairOrderManager.addWorks(order.getId(), List.of(work));
        System.out.println("Added work to repair order #" + order.getId());
    }

    private void diagnoseOrder(Scanner scanner) {
        Order order = selectItem(scanner, "repair order", orderService.findAll(),
                candidate -> "status " + candidate.getStatus());
        if (order == null) {
            return;
        }

        repairOrderManager.diagnose(order.getId());
        System.out.println("Diagnosed repair order #" + order.getId());
    }

    private void demonstrateOptimisticLocking() {
        Long orderId = createTestOrder();

        // Двоє "користувачів" читають одне й те саме замовлення (однакова версія)
        Order userA = orderService.findById(orderId);
        Order userB = orderService.findById(orderId);
        System.out.println("A and B read order #" + orderId + ", version = " + userA.getVersion());

        // B зберігає першим: версія в БД зростає
        userB.setPriority(Priority.URGED);
        orderService.save(userB);
        System.out.println("B saved, version in DB = " + orderService.findById(orderId).getVersion());

        // A зберігає зі старою версією -> конфлікт
        userA.setPriority(Priority.NORMAL);
        try {
            orderService.save(userA);
            System.out.println("Conflict NOT detected (unexpected)");
        } catch (OptimisticLockingFailureException e) {
            System.out.println("Conflict detected: " + e.getClass().getSimpleName());
        }
    }

    private Long createTestOrder() {
        Client client = new Client();
        client.setName("Ivan");
        client.setSurName("Petrenko");
        client = clientService.create(client);

        Car car = new Car();
        car.setMark("VW");
        car.setModel("Golf");
        car.setYear(2015);
        car.setVinCode(UUID.randomUUID().toString().replace("-", "").substring(0, 17).toUpperCase());
        car = repairOrderManager.createCar(car, client.getId());

        return repairOrderManager.createOrder(car.getId(), Priority.NORMAL).getId();
    }

    private void runAction(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            System.out.println("Action failed: " + e.getMessage());
        }
    }

    private String readText(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private int readInt(Scanner scanner, String prompt) {
        return Integer.parseInt(readText(scanner, prompt));
    }

    private <T> T selectItem(Scanner scanner, String entityName, List<T> items,
                             java.util.function.Function<T, String> description) {
        if (items.isEmpty()) {
            System.out.println("No " + entityName + " records found. Create one first.");
            return null;
        }

        System.out.println("Select " + entityName + ":");
        for (int i = 0; i < items.size(); i++) {
            System.out.println((i + 1) + " - " + description.apply(items.get(i)));
        }
        int choice = readInt(scanner, "Number: ");
        if (choice < 1 || choice > items.size()) {
            throw new IllegalArgumentException("Select a number from the displayed list");
        }
        return items.get(choice - 1);
    }

    private BigDecimal readBigDecimal(Scanner scanner, String prompt) {
        return new BigDecimal(readText(scanner, prompt));
    }

    private <T extends Enum<T>> T readEnum(Scanner scanner, String prompt, Class<T> enumType) {
        return Enum.valueOf(enumType, readText(scanner, prompt).toUpperCase(Locale.ROOT));
    }
}