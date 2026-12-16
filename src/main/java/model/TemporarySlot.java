package model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;
import jakarta.data.repository.OrderBy;
import jakarta.data.repository.Query;
import io.quarkus.qute.TemplateData;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.NotNull;

@TemplateData
@Entity
public class TemporarySlot extends ManagedEntity {
	
	@Field("startDate")
	@NotNull
	public Date startDate;
	
	@Field("endDate")
	@NotNull
	public Date endDate;
	
	@Field("labelEN")
	public String labelEN;
	@Field("labelFR")
	public String labelFR;
	
	@Enumerated(EnumType.STRING)
	public BreakType isBreak;

	@Override
	public String toString() {
		SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
		SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm");
		
		StringBuffer strbuf = new StringBuffer();
		
		strbuf.append(dateFormat.format(startDate))
		      .append(" [")
		      .append(timeFormat.format(startDate))
			  .append(" - ")
			  .append(timeFormat.format(endDate))
			  .append("]");

		strbuf.append(" " + labelEN);
		
		if (isBreak != null) {
			strbuf.append(" (" + isBreak.getCode() + ")");
		}

		return strbuf.toString();
	}

    public interface Repo extends ManagedRepository<TemporarySlot> {

    	@Query("where cast(startDate as date) = cast(:day as date)")
    	@OrderBy("startDate")
    	List<TemporarySlot> findPerDay(Date day);

    	/** All distinct days having at least one temporary slot, in chronological order. */
    	@Query("select distinct date_trunc('day', startDate) from TemporarySlot order by date_trunc('day', startDate)")
    	List<Date> findDays();
    }
}
