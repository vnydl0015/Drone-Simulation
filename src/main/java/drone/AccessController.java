// Team Number: Wed-16:00-Team-03
// Singleton pattern is based on https://www.geeksforgeeks.org/singleton-design-pattern/

package drone;

// AccessController manages a drone state and its requesting location through granting access
class AccessController {

    // It has a singleton pattern with 1 global static variable
    private static AccessController controller = null;

    // constructor is private
    private AccessController() {}

    // a method to create this 1 variable
    public static AccessController createController() {
        if (controller == null) controller = new AccessController();
        return controller;
    }

    // this method was extracted from Drone. It manages location and state of a drone
    // no code within this method was modified
    void grantAccess(Location location, Drone drone) {
        switch (drone.state) {
            case TransitToSuburb:
                if (drone.location != null) drone.location.departDrone();
                location.arriveDrone(drone);
                drone.state = Drone.State.TransitToDelivery;
                break;
            case TransitToDelivery:
                if (drone.location != null) drone.location.departDrone();
                location.arriveDrone(drone);
                if (location.id.deliveryAddress(drone.parcel.myStreet(), drone.parcel.myHouse())) {
                    drone.state = Drone.State.Delivering;
                }
                break;
            case TransitToExit:
                if (drone.location != null) drone.location.departDrone();
                location.arriveDrone(drone);
                if (location == drone.suburb.getExit()) {
                    drone.state = Drone.State.TransitToCentre;
                    drone.transDuration = drone.dispatchCentre.timeToSuburb;
                }
                break;
            default:
                assert false : drone.id + " access granted to " + location.id + " in non-requesting state " + drone.state;
        }
    }

}
