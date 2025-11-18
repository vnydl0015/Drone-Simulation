// Team Number: Wed-16:00-Team-03

package drone;
import java.util.*;

class DispatchCentre implements Simulation.Tickable {
    final int numdrones;
    public final int timeToSuburb;
    public final int weightThreshold;
    final Queue<Parcel> waitingForDelivery;
    final Set<Drone> drones;
    final Map<Location,List<Drone>> requests = new LinkedHashMap<>();
    AccessController controller = AccessController.createController();

    // for the third extension
    enum Priority {
        First, Second, Third, Remaining }

    public boolean someItems() {
        return !waitingForDelivery.isEmpty();
    }

    DispatchCentre(Suburb suburb, int timeToSuburb, int numdrones, int weightThreshold) {
        this.timeToSuburb = timeToSuburb; // Distance away suburb is from dispatch centre
        this.weightThreshold = weightThreshold;
        this.numdrones = numdrones;
        waitingForDelivery = new LinkedList<>();
        drones = new HashSet<>();
        for (int i = 0; i < numdrones; i++) drones.add(new Drone(this, suburb));
        Simulation.register(this);

        // Add "backwards paths" ordering of locations to request map
        for (Location l = suburb.backAvenue; l != null; l = l.getRoad(Suburb.Direction.SOUTH)) {
            requests.put(l, new ArrayList<>());
        }
        for (int i = 0; i < suburb.NUMSTREETS; i++) {
            Location e = suburb.streets[i];
            for (int j = 0; j < suburb.NUMHOUSES; j++) e = e.getRoad(Suburb.Direction.EAST);
            for (int j = 0; j < suburb.NUMHOUSES; j++) {
                e = e.getRoad(Suburb.Direction.WEST);
                requests.put(e, new ArrayList<>());
            }
        }
        Location e = suburb.outAvenue;
        while (e.getRoad(Suburb.Direction.SOUTH) != null) e = e.getRoad(Suburb.Direction.SOUTH);
        for (Location l = e; l != null; l = l.getRoad(Suburb.Direction.NORTH)) {
            requests.put(l, new ArrayList<>());
        }
        // System.out.println(requests.keySet());
    }

    void arrive(List<Parcel> parcels) {
        for (Parcel parcel : parcels) {
            waitingForDelivery.add(parcel);
            String s = "Arrived: " + parcel;
            System.out.println(s);
            Simulation.logger.logEvent("%5d: %s\n", Simulation.now(), s);        }
    }

    boolean isHeavy(Parcel parcel) {
        return parcel.myWeight() > weightThreshold;
    }

    public void requestDispatch(Drone drone) {
        if (!waitingForDelivery.isEmpty()) {
            drone.dispatch(waitingForDelivery.remove());
            drones.remove(drone);
        } else {
            drones.add(drone);  // Track waiting drones
        }
    }

    public boolean allDronesBack() { return drones.size() == numdrones; }

    // Better access to contended locations
    void requestAccess(Drone drone, Location location) {
        // if (location.drone == null) controller.grantAccess(location, drone); // First in first served
        requests.get(location).add(drone);
    }

    // get priority based on extension 3
    // adapted from https://stackoverflow.com/questions/59925415/arraylist-sort-by-priority
    Priority getPriority(Drone drone) {
        Priority priority = Priority.Remaining;
        // drones that are carrying parcel
        if (drone.parcel != null) {
            if (drone.parcel.isFragile()) {
                return Priority.First;
            }
            if (isHeavy(drone.parcel)) {
                return Priority.Second;
            }
            // drones that don't carry any parcel (after finishing delivering)
        } else {
            if (drone.wasCarryingFragile) {
                return Priority.First;
            }
            if (drone.wasCarryingHeavy) {
                return Priority.Second;
            }
        }
        // order by location to the south of the requested location (they have travelled further)
        if (drone.isSouthToExit()) return Priority.Third;
        return priority;
    }

    // Ticked after all drones have been recorded in request map and grant access based on priorities
    public void tick() {
        for (Map.Entry<Location, List<Drone>> entry : requests.entrySet()) {

            if (entry.getValue().isEmpty()) continue;

            // reorder the drone based on priorities for each requested location
            // adapted from https://stackoverflow.com/questions/8007108/java-sorting-based-on-enum-constants
            entry.getValue().sort((drone1, drone2) ->
                    Integer.compare(getPriority(drone1).ordinal(), getPriority(drone2).ordinal()));

            // granting access to each drone
            for (Drone currDrone: entry.getValue()) {
                if (entry.getKey().isAvailable()) {
                    controller.grantAccess(entry.getKey(), currDrone);
                }
            }
            // reset array for each location
            entry.setValue(new ArrayList<>());
        }
    }

}
