package rest;

import model.Configuration_;
import model.Organiser_;
import model.PreviousSpeaker_;
import model.PricePackDate_;
import model.PricePack_;
import model.Slot_;
import model.Speaker_;
import model.Sponsor_;
import model.TalkTheme_;
import model.TalkType_;
import model.Talk_;
import model.TemporarySlot_;
import model.Track_;
import io.quarkiverse.renarde.Controller;
import io.quarkiverse.renarde.transporter.DatabaseTransporter;
import jakarta.transaction.Transactional;
import model.Configuration;
import model.Organiser;
import model.PreviousSpeaker;
import model.PricePack;
import model.PricePackDate;
import model.Slot;
import model.Speaker;
import model.Sponsor;
import model.Talk;
import model.TalkTheme;
import model.TalkType;
import model.TemporarySlot;
import model.Track;

public class Serialiser extends Controller {
	
	@Transactional
	public String json() {
		return DatabaseTransporter.export((entityType, fieldName, value) -> {
			if(entityType == Speaker.class) {
				// make sure we remove confidential info
				switch(fieldName) {
				case "email":
				case "phone":
					return null;
				}
			}
			if(entityType == Talk.class) {
				// whoever has this can submit the slides of the talk, and a new one is generated on import
				if(fieldName.equals("slidesSecret"))
					return null;
			}
			return value;
		}, 
				// FIXME: this could be better, somehow
				Configuration_.repo().listAll(),
				Organiser_.repo().listAll(),
				PreviousSpeaker_.repo().listAll(),
				PricePack_.repo().listAll(),
				PricePackDate_.repo().listAll(),
				Slot_.repo().listAll(),
				Speaker_.repo().listAll(), 
				Sponsor_.repo().listAll(),
				Talk_.repo().listAll(),
				TalkTheme_.repo().listAll(),
				TalkType_.repo().listAll(),
				TemporarySlot_.repo().listAll(),
				Track_.repo().listAll());
	}
}
