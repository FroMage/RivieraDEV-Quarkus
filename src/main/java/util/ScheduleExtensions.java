package util;

import java.util.Date;
import java.util.List;

import io.quarkus.qute.TemplateExtension;
import model.Slot;
import model.Slot_;
import model.TemporarySlot;
import model.TemporarySlot_;

/**
 * Template access to the schedule queries, which now live on the entity repositories.
 */
@TemplateExtension(namespace = "schedule")
public class ScheduleExtensions {

    public static List<Slot> slotsPerDay(Date day) {
        return Slot_.repo().findPerDay(day);
    }

    public static List<Slot> multiSlotsPerDay(Date day) {
        return Slot_.repo().findMultiPerDay(day);
    }

    public static List<TemporarySlot> temporarySlotsPerDay(Date day) {
        return TemporarySlot_.repo().findPerDay(day);
    }
}
