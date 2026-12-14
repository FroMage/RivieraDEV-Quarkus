package model;

import java.text.SimpleDateFormat;
import java.util.Date;

import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class PricePackDate extends ManagedEntity {

	@NotNull
    public Date blindBirdEndDate;

	@NotNull
    public Date earlyBirdEndDate;

	@NotNull
    public Date regularEndDate;

    @Override
    public String toString() {
      SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
    
      StringBuffer strbuf = new StringBuffer();
		  strbuf.append(dateFormat.format(blindBirdEndDate))
		    .append(" - ")
		    .append(dateFormat.format(earlyBirdEndDate))
			  .append(" - ")
			  .append(dateFormat.format(regularEndDate));
      return strbuf.toString();
    }

    public interface Repo extends ManagedRepository<PricePackDate> {
    }
}
