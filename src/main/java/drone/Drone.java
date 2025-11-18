// Team Number: Wed-16:00-Team-03

package drone;

class Drone implements Simulation.Tickable {
    static int count = 1;
    final String id;
    final DispatchCentre dispatchCentre;
    final Suburb suburb;
    Location location;
    Parcel parcel = null;
    enum State {
        WaitingForDispatch,TransitToSuburb, TransitToDelivery, Delivering, TransitToExit, TransitToCentre, Recharge}
    State state = State.WaitingForDispatch;
    int transDuration; // Elapsed time before next transition occurs

    boolean skipFragile = true;
    boolean wasCarryingFragile = false;
    boolean wasCarryingHeavy = false;

    Drone(DispatchCentre dispatchCentre, Suburb suburb) {
        this.dispatchCentre = dispatchCentre;
        this.suburb = suburb;
        this.id = "D" + count++;
        location = null;
        Simulation.register(this);
    }

    // check if the drone is in one of the following 3 states
    private boolean deliveryInProgress() {
        return (state == State.TransitToSuburb || state == State.TransitToDelivery || state == State.Delivering);
    }

    public void tick() {
        // check fragile parcel using skipFragile
        if (parcel != null && parcel.isFragile() && deliveryInProgress() && (skipFragile = !skipFragile)) {
            return;
        } else {
            skipFragile = false;
        }

        Location nextLocation;
        switch (state) {
            case WaitingForDispatch:
                dispatchCentre.requestDispatch(this);
                break;
            case TransitToSuburb:
                if (transDuration > 0) {
                    transDuration--;
                } else {
                    dispatchCentre.requestAccess(this, suburb.getEntry());
                }
                break;
            case TransitToDelivery:
                // Counterclockwise: south to parcel street then east to parcel house
                nextLocation = location.getRoad(Suburb.Direction.EAST);
                // East - looking for delivery location - must be a street
                if (nextLocation == null || !((Suburb.StreetId) nextLocation.id).sameStreet(parcel.myStreet())) {
                    // not currently next to parcel address street
                    nextLocation = location.getRoad(Suburb.Direction.SOUTH);
                }
                assert nextLocation != null :
                    "Reached " + location.id + " without finding street:" + parcel.myStreet();
                dispatchCentre.requestAccess(this, nextLocation);
                break;
            case Delivering:
                if (parcel == null) {
                    location.endDelivery();
                    state = State.TransitToExit;
                } else {
                    location.startDelivery();
                    Simulation.deliver(parcel);
                    parcel = null;
                }
                break;
            case TransitToExit:
                // Counterclockwise: east to Back Ave then north to exit
                nextLocation = location.getRoad(Suburb.Direction.EAST);
                if (nextLocation == null) {
                    nextLocation = location.getRoad(Suburb.Direction.NORTH);
                }
                assert nextLocation != null : "Can't go east or north from " + location.id;
                dispatchCentre.requestAccess(this, nextLocation);
                break;
            case TransitToCentre:
                if (location != null) location.departDrone();
                if (transDuration > 0) {
                        transDuration--;
                } else {
                        state = State.Recharge;
                }
                break;
            case Recharge:
                state = State.WaitingForDispatch;
                break;
        }
    }

    // check if the drone is south to the requested location
    boolean isSouthToExit() {
        return this.location != null && this.state == State.TransitToExit &&
                this.location.getRoad(Suburb.Direction.EAST) == null;
    }

    void dispatch(Parcel parcel) {
        assert state == State.WaitingForDispatch : id + " dispatched when not waiting for dispatch";
        this.parcel = parcel;
        transDuration = dispatchCentre.timeToSuburb;
        state = State.TransitToSuburb;
        // updates priority info
        wasCarryingFragile = parcel.isFragile;
        wasCarryingHeavy = dispatchCentre.isHeavy(parcel);
    }

    public String toString() { return id; }

    void setLocation(Location location) { this.location = location; }

    Location getLocation() { return location; }

    public void add(Parcel item) {
        parcel = item;
    }

}
