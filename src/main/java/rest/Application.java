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
import java.sql.Blob;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.RestPath;
import org.jboss.resteasy.reactive.RestQuery;
import org.jboss.resteasy.reactive.common.jaxrs.AbstractResponseBuilder;

import io.quarkiverse.renarde.pdf.Pdf;
import io.quarkiverse.renarde.security.ControllerWithUser;
import io.quarkiverse.renarde.util.FileUtils;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateGlobal;
import io.quarkus.qute.TemplateInstance;
import io.smallrye.common.annotation.Blocking;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Request;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.ResponseBuilder;
import model.Configuration;
import model.Language;
import model.Level;
import model.Organiser;
import model.PreviousSpeaker;
import model.PricePack;
import model.PricePackCurrentState;
import model.PricePackDate;
import model.PricePackPeriod;
import model.Slot;
import model.Speaker;
import model.Sponsor;
import model.SponsorShip;
import model.Talk;
import model.TalkTheme;
import model.TalkType;
import model.TemporarySlot;
import model.Track;
import model.User;
import util.BannerCache;
import util.DateUtils;

@Blocking
public class Application extends ControllerWithUser<User> {

    @Inject
    BannerCache bannerCache;

	@CheckedTemplate
	public static class Templates {
		public static native TemplateInstance index(String promotedPage2, boolean displayCountdown, String eventStartDateStr, 
				String eventEndDateStr, String googleMapApiKey, boolean displayPreviousSpeakers, 
				Map<SponsorShip, List<Sponsor>> sponsors, boolean lunchesAndPartySoldOut, 
				List<Sponsor> sponsorsPreviousYears, List<PreviousSpeaker> speakersPreviousYears, 
				List<Speaker> speakersStar, String sponsoringLeafletUrl, String cancelledUrl);

		public static native TemplateInstance photos();

		public static native TemplateInstance access();

		public static native TemplateInstance coc();

		public static native TemplateInstance subscribe(String ticketingUrl, boolean ticketingIsOpen,
				String ticketingTrainingUrl, boolean ticketingTrainingIsOpen,
				List<PricePackCurrentState> pricePackCurrentStateList);

		public static native TemplateInstance schedule(boolean displayFullSchedule, boolean displayNewSpeakers,
				boolean displayTalks, List<Date> days, List<Track> tracks, Language[] languages,
				Map<Date, List<Track>> tracksPerDays, List<TalkTheme> themes, List<TalkType> types, Level[] levels);

		public static native TemplateInstance scheduleSuperSecret(List<Date> days, List<Track> tracks,
				Map<Date, List<Track>> tracksPerDays, List<TalkTheme> themes, List<TalkType> types, Level[] levels,
				Language[] languages);

		public static native TemplateInstance talks(List<TalkTheme> themes, Level[] levels, List<Talk> talks,
				List<TalkType> types, Language[] languages);

		public static native TemplateInstance speakers(List<Speaker> speakers, List<PreviousSpeaker> speakersPreviousYears,
				boolean displayPreviousSpeakers);

		public static native TemplateInstance speaker(Speaker speaker);
		public static native TemplateInstance speakerBanner(Speaker speaker);

		public static native TemplateInstance sponsor(Sponsor sponsor);
		public static native TemplateInstance sponsorBanner(Sponsor sponsor);

		public static native TemplateInstance talk(Talk talk, boolean displayFullSchedule);
        public static native TemplateInstance talkBanner(Talk talk);

		public static native TemplateInstance organisers(List<Organiser> orgas);

		public static native TemplateInstance organiser(Organiser orga);

		public static native TemplateInstance fishMarket(List<Track> tracksForDay, Date day);

		public static native TemplateInstance live(List<Track> tracks);

		public static native TemplateInstance liveTrack(List<Track> tracks, String track, List<Talk> keynotes);

		public static native TemplateInstance liveTwitter(List<Track> tracks, String track, List<Talk> keynotes);

		public static native TemplateInstance schools(SponsorShip sponsorShip, List<Sponsor> sponsors);

		public static native TemplateInstance submitSlides(Talk talk);
	}
	
    @TemplateGlobal
    public static class ApplicationGlobals {
    	
    	public static String promotedPage() {
    		return Configuration_.repo().getPromotedPage();
    	}
    	public static boolean displayTalks() {
    		return Configuration_.repo().displayTalks();
    	}
    	public static boolean ticketingIsOpen() {
    		return Configuration_.repo().ticketingIsOpen();
    	}
    	public static boolean displayNewSpeakers() {
    		return Configuration_.repo().displayNewSpeakers();
    	}
    	public static boolean cfpIsOpened() {
    		return Configuration_.repo().cfpIsOpened();
    	}
    	public static String cfpUrl() {
    		return Configuration_.repo().getCfpUrl();
    	}
    }

    public void fr(@RestQuery String url) {
        i18n.set("fr");
        // some links call us withour a url, no idea why, but avoid an NPE
        // make sure we never redirect to foreign sites: this is used by malwares to hide themselves
        if(url != null && !url.isEmpty() && url.startsWith(uriInfo.getBaseUri().toString()))
        	seeOther(url);
        else
        	index();
    }

    public void en(@RestQuery String url) {
        i18n.set("en");
        // some links call us withour a url, no idea why, but avoid an NPE
        // make sure we never redirect to foreign sites: this is used by malwares to hide themselves
        if(url != null && !url.isEmpty() && url.startsWith(uriInfo.getBaseUri().toString()))
        	seeOther(url);
        else
        	index();
    }

    @Path("/")
    public TemplateInstance index() {
        String promotedPage2 = Configuration_.repo().getPromotedPage2();

        String eventStartDateStr = Configuration_.repo().getEventStartDate();
        String eventEndDateStr = Configuration_.repo().getEventEndDate();
        boolean displayCountdown = false;
        if (eventStartDateStr != null && eventEndDateStr != null) {
            SimpleDateFormat isoDateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            Date now = new Date();
            try {
                Date eventStartDate = isoDateFormat.parse(eventStartDateStr);
                Date eventEndDate = isoDateFormat.parse(eventEndDateStr); // Just test that the format is correct
                displayCountdown = now.before(eventStartDate);
            } catch (ParseException e) {
                e.printStackTrace();
                // Do nothing more, displayCountdown is already set to false
            }
        }

        String googleMapApiKey = Configuration_.repo().getGoogleMapApiKey();

        Sponsor.SponsorsToDisplay sponsorsToDisplay = Sponsor_.repo().getSponsorsToDisplay();
        Map<SponsorShip, List<Sponsor>> sponsors = sponsorsToDisplay.getSponsors();
        List<Sponsor> sponsorsPreviousYears = sponsorsToDisplay.getSponsorsPreviousYears();
        List<PreviousSpeaker> speakersPreviousYears = PreviousSpeaker_.repo().findAllOrderedByLastName();
        List<Speaker> speakersStar = Speaker_.repo().findStars();

        boolean lunchesAndPartySoldOut = sponsors.get(SponsorShip.Lunches) != null
                && sponsors.get(SponsorShip.Lunches).size() > 0 && sponsors.get(SponsorShip.Party) != null
                && sponsors.get(SponsorShip.Party).size() > 0;

        boolean displayPreviousSpeakers = !Configuration_.repo().displayNewSpeakers();

        String sponsoringLeafletUrl = Configuration_.repo().getSponsoringLeafletUrl();
        
        String cancelledUrl = Configuration_.repo().getCancelledUrl();

        return Templates.index(promotedPage2, displayCountdown, eventStartDateStr, eventEndDateStr, googleMapApiKey,
                displayPreviousSpeakers, sponsors, lunchesAndPartySoldOut, sponsorsPreviousYears, speakersPreviousYears,
                speakersStar, sponsoringLeafletUrl, cancelledUrl);
    }

    @Path("/photos")
    public TemplateInstance photos() {
        return Templates.photos();
    }

    @Path("/about")
    public void about() {
        organisers();
    }

    @Path("/access")
    public TemplateInstance access() {
        return Templates.access();
    }

    @Path("/coc")
    public TemplateInstance coc() {
        return Templates.coc();
    }

    @Path("/subscribe")
    public TemplateInstance subscribe() {
        String ticketingUrl = Configuration_.repo().getTicketingUrl();
        boolean ticketingIsOpen = Configuration_.repo().ticketingIsOpen();
        String ticketingTrainingUrl = Configuration_.repo().getTicketingTrainingUrl();
        boolean ticketingTrainingIsOpen = Configuration_.repo().ticketingTrainingIsOpen();

        List<PricePack> pricePacks = PricePack_.repo().listAll();
        List<PricePackDate> pricePackDatesList = PricePackDate_.repo().listAll();
        PricePackDate pricePackDates = null;
        if (pricePackDatesList != null && pricePackDatesList.size() >= 1) {
            pricePackDates = pricePackDatesList.get(0);
        }
        List<PricePackCurrentState> pricePackCurrentStateList = new ArrayList<PricePackCurrentState>();
        Date now = new Date();
        for (PricePack pricePack : pricePacks) {
            Integer currentPrice = null;
            Integer maxPrice = null;
            PricePackPeriod currentPeriod = null;
            Long remainingDays = null;
            if (now.before(pricePackDates.blindBirdEndDate)) {
                currentPeriod = PricePackPeriod.BLIND_BIRD;
                currentPrice = pricePack.blindBirdPrice;
                maxPrice = pricePack.regularPrice;
                remainingDays = DateUtils.getDaysBetweenDates(now, pricePackDates.blindBirdEndDate);
            } else if (now.before(pricePackDates.earlyBirdEndDate)) {
                currentPeriod = PricePackPeriod.EARLY_BIRD;
                currentPrice = pricePack.earlyBirdPrice;
                maxPrice = pricePack.regularPrice;
                remainingDays = DateUtils.getDaysBetweenDates(now, pricePackDates.earlyBirdEndDate);
            } else {
                currentPeriod = PricePackPeriod.REGULAR;
                currentPrice = pricePack.regularPrice;
                if (now.before(pricePackDates.regularEndDate)) {
                    remainingDays = DateUtils.getDaysBetweenDates(now, pricePackDates.regularEndDate);
                }
            }
            pricePackCurrentStateList.add(new PricePackCurrentState(pricePack.type, currentPrice, maxPrice,
                    pricePack.studentPrice, currentPeriod, remainingDays, pricePack.soldOut));
        }

        return Templates.subscribe(ticketingUrl, ticketingIsOpen, ticketingTrainingUrl, ticketingTrainingIsOpen, pricePackCurrentStateList);
    }

    @Path("/schedule")
    public TemplateInstance schedule() {
        boolean displayFullSchedule = Configuration_.repo().displayFullSchedule();
        boolean displayNewSpeakers = Configuration_.repo().displayNewSpeakers();
        boolean displayTalks = Configuration_.repo().displayTalks();

        List<Date> days = null;
        if (!displayFullSchedule) {
            days = TemporarySlot_.repo().findDays();
        } else {
            days = Slot_.repo().findDays();
        }
        List<Track> tracks = Track_.repo().listAll();
        Collections.sort(tracks);
        List<TalkTheme> themes = TalkTheme_.repo().findUsedThemes();
        List<TalkType> types = TalkType_.repo().findUsedTypes();
        Collections.sort(types);
        Level[] levels = Level.values();
        Language[] languages = Language.values();
        Map<Date, List<Track>> tracksPerDays = new HashMap<Date, List<Track>>();
        for (Date day : days) {
            List<Track> tracksPerDay = Talk_.repo().findTracksPerDay(day);
            Collections.sort(tracksPerDay);
            tracksPerDays.put(day, tracksPerDay);
        }

        return Templates.schedule(displayFullSchedule, displayNewSpeakers, displayTalks, days, tracks, languages, tracksPerDays, themes, types, levels);
    }

    @Path("/schedule-supersecret")
    public TemplateInstance scheduleSuperSecret() {
        List<Date> days = (List)Slot_.repo()
                .list("select distinct date_trunc('day', startDate) from Slot ORDER BY date_trunc('day', startDate)");
        List<Track> tracks = Track_.repo().listAll();
        List<TalkTheme> themes = TalkTheme_.repo().findUsedThemes();
        List<TalkType> types = TalkType_.repo().findUsedTypes();
        Collections.sort(types);
        Level[] levels = Level.values();
        Map<Date, List<Track>> tracksPerDays = new HashMap<Date, List<Track>>();
        for (Date day : days) {
            List<Track> tracksPerDay = Talk_.repo().findTracksPerDay(day);
            Collections.sort(tracksPerDay);
            tracksPerDays.put(day, tracksPerDay);
        }
        Language[] languages = Language.values();
        return Templates.scheduleSuperSecret(days, tracks, tracksPerDays, themes, types, levels, languages);
    }

    @Path("/talks")
    public TemplateInstance talks() {
        if (!Configuration_.repo().displayTalks()) {
            index();
        }

        List<TalkTheme> themes = TalkTheme_.repo().findUsedThemes();
        Level[] levels = Level.values();
        List<TalkType> types = TalkType_.repo().findUsedTypes();
        Collections.sort(types);
        List<Talk> talks = Talk_.repo().findVisibleInTalksPage();
        Collections.sort(talks);
        Language[] languages = Language.values();
        return Templates.talks(themes, levels, talks, types, languages);
    }
    
    @Path("/speakers")
    public TemplateInstance speakers() {
        List<Speaker> speakers = Speaker_.repo().findAllOrderedByLastName();
        List<PreviousSpeaker> speakersPreviousYears = PreviousSpeaker_.repo().findAllOrderedByLastName();
        boolean displayPreviousSpeakers = !Configuration_.repo().displayNewSpeakers();

        return Templates.speakers(speakers, speakersPreviousYears, displayPreviousSpeakers);
    }

    @Path("/speaker")
    public TemplateInstance speaker(@RestPath Long id) {
        Speaker speaker = Speaker_.repo().findById(id);
        notFoundIfNull(speaker);
        return Templates.speaker(speaker);
    }

    @Path("/sponsor")
    public TemplateInstance sponsor(@RestPath Long id) {
        Sponsor sponsor = Sponsor_.repo().findById(id);
        notFoundIfNull(sponsor);
        return Templates.sponsor(sponsor);
    }

    @Path("/session")
    public TemplateInstance talk(@RestPath Long id) {
        Talk talk = Talk_.repo().findById(id);
        notFoundIfNull(talk);
        boolean displayFullSchedule = Configuration_.repo().displayFullSchedule();
        return Templates.talk(talk, displayFullSchedule);
    }

    @Path("/talk/{secret}/submit-slides")
    public TemplateInstance submitSlides(String secret) {
        Talk talk = Talk_.repo().findBySlidesSecret(secret).orElse(null);
        notFoundIfNull(talk);
        return Templates.submitSlides(talk);
    }

    @Path("/talk/{secret}/submit-slides")
    @POST
    public void submitSlidesPost(String secret, @RestForm String slidesUrl) {
        Talk talk = Talk_.repo().findBySlidesSecret(secret).orElse(null);
        notFoundIfNull(talk);
        String url = slidesUrl == null ? "" : slidesUrl.trim();
        if (isWebUrl(url)) {
            talk.slidesUrl = url;
            flash("message", "Slides URL saved successfully!");
        } else {
            // this is used as the target of a link on the page of the talk, so it must not be a javascript: one
            flash("message", "Please enter a link starting with http:// or https://");
        }
        submitSlides(secret);
    }

    private static boolean isWebUrl(String url) {
        try {
            java.net.URI uri = new java.net.URI(url);
            return uri.getScheme() != null
                    && (uri.getScheme().equalsIgnoreCase("http") || uri.getScheme().equalsIgnoreCase("https"))
                    && uri.getHost() != null;
        } catch (java.net.URISyntaxException e) {
            return false;
        }
    }

    @Path("/sponsors")
    public void sponsors() {
        // Redirect to an anchor on home page
        seeOther("/#sponsors");

        // Keep old code because previous sponsors is not yet implemented on new site
        // SponsorsToDisplay sponsorsToDisplay = getSponsorsToDisplay();
        // Map<SponsorShip, List<Sponsor>> sponsors = sponsorsToDisplay.getSponsors();
        // List<Sponsor> sponsorsPreviousYears =
        // sponsorsToDisplay.getSponsorsPreviousYears();

        // render(sponsors, sponsorsPreviousYears);
    }

    @Path("/becomeSponsor")
    public void becomeSponsor() {
        String sponsoringLeafletUrl = Configuration_.repo().getSponsoringLeafletUrl();

        // Until becomeSponsor.html has a new design
        seeOther(sponsoringLeafletUrl);

        // render(sponsoringLeafletUrl);
    }

    @Transactional
    public Response previousSpeakerPhoto(@RestPath Long id, Request request) {
        PreviousSpeaker speaker = PreviousSpeaker_.repo().findById(id);
        notFoundIfNull(speaker);
        if (speaker.photo == null)
            seeOther("/static/images/mascotte/Ray_Cool.jpg");
        return binary(speaker.photo, speaker.lastUpdated, request);
    }

    private Response binary(Blob photo, Date lastUpdated, Request request) {
    	if(lastUpdated != null) {
    		// Workaround for https://github.com/quarkusio/quarkus/issues/41110
    		// truncate milliseconds for comparison
    		Date forComparison = new Date((lastUpdated.getTime() / 1000) * 1000);
    		ResponseBuilder cacheResponse = request.evaluatePreconditions(forComparison);
    		if(cacheResponse != null) {
    			return cacheResponse.build();
    		}
    	}
    	byte[] bytes;
		try {
			bytes = photo.getBytes(1, (int) photo.length());
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
    	return Response.ok(bytes, FileUtils.getMimeType(null, bytes))
        		// Workaround for https://github.com/quarkusio/quarkus/issues/41110
    			.header(HttpHeaders.LAST_MODIFIED, AbstractResponseBuilder.getDateFormatRFC822().format(lastUpdated)).build();
	}

    @Transactional
	public Response speakerPhoto(@RestPath Long id, Request request) {
        Speaker speaker = Speaker_.repo().findById(id);
        notFoundIfNull(speaker);
        if (speaker.photo == null)
            seeOther("/static/images/mascotte/Ray_Cool.jpg");
        return binary(speaker.photo, speaker.lastUpdated, request);
    }

    @Transactional
    public Response sponsorLogo(@RestPath Long id, Request request) {
        Sponsor sponsor = Sponsor_.repo().findById(id);
        notFoundIfNull(sponsor);
        return binary(sponsor.logo, sponsor.lastUpdated, request);
    }

    @Transactional
    public Response orgaPhoto(@RestPath Long id, Request request) {
        Organiser organiser = Organiser_.repo().findById(id);
        notFoundIfNull(organiser);
        if (organiser.photo == null)
            seeOther("/static/images/mascotte/Ray_Badass.jpg");
        return binary(organiser.photo, organiser.lastUpdated, request);
    }

    @Path("/team")
    public TemplateInstance organisers() {
        List<Organiser> orgas = Organiser_.repo().organisers();
        return Templates.organisers(orgas);
    }

    @Path("/team")
    public TemplateInstance organiser(@RestPath Long id) {
        Organiser orga = Organiser_.repo().findById(id);
        notFoundIfNull(orga);
        return Templates.organiser(orga);
    }

    @Path("/fishmarket")
    public TemplateInstance fishMarket(@RestPath String date) throws ParseException {
        Date day = new Date(System.currentTimeMillis());
        if (date != null) {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
            day = format.parse(date);
        }
        List<Track> tracksForDay = Talk_.repo().findTracksPerDay(day);
        return Templates.fishMarket(tracksForDay, day);
    }

    @Path("/like-talk")
    @POST
    public Integer likeTalk(@RestPath Long id) {
        Talk talk = Talk_.repo().findById(id);
        if (talk != null) {
            talk.like();
        }
        if (getUser() != null) {
            // Return nb of likes only for connected user (i.e. admin)
            return talk.nbLikes;
        }
        return null;
    }

    @Path("/unlike-talk")
    @POST
    public Integer unlikeTalk(@RestPath Long id) {
        Talk talk = Talk_.repo().findById(id);
        if (talk != null) {
            talk.unlike();
        }
        if (getUser() != null) {
            // Return nb of likes only for connected user (i.e. admin)
            return talk.nbLikes;
        }
        return null;
    }

    @Path("/live")
    public TemplateInstance live() {
        List<Track> tracks = Track_.repo().listAll();
        Collections.sort(tracks);
        return Templates.live(tracks);
    }

    @Path("/live")
    public TemplateInstance liveTrack(@RestPath String track) {
        List<Track> tracks = Track_.repo().listAll();
        Collections.sort(tracks);
        List<Talk> keynotes = Talk_.repo().findKeynotes();
        return Templates.liveTrack(tracks, track, keynotes);
    }

    @Path("/live-twitter")
    public TemplateInstance liveTwitter(@RestPath String track) {
        List<Track> tracks = Track_.repo().listAll();
        Collections.sort(tracks);
        List<Talk> keynotes = Talk_.repo().findKeynotes();
        return Templates.liveTwitter(tracks, track, keynotes);
    }

    @Path("/schools")
    public TemplateInstance schools() {
        SponsorShip sponsorShip = SponsorShip.Schools;
        List<Sponsor> sponsors = Sponsor_.repo().findByLevel(sponsorShip);
        return Templates.schools(sponsorShip, sponsors);
    }

    @Path("/speaker-banner")
    public TemplateInstance speakerBanner(@RestPath Long id, @RestPath String language) {
        Speaker speaker = Speaker_.repo().findById(id);
        notFoundIfNull(speaker);
        i18n.setForCurrentRequest(language);
        return Templates.speakerBanner(speaker);
    }

    @Produces(Pdf.IMAGE_PNG)
    @Path("/speaker-banner/{id}/{language}.png")
    public Response speakerBannerImage(@RestPath Long id, @RestPath String language, Request request) {
        Speaker speaker = Speaker_.repo().findById(id);
        notFoundIfNull(speaker);
        BannerCache.Key key = bannerCache.key("speaker", language).add(speaker);
        // the banner lists the talks of the speaker
        speaker.talks.forEach(key::add);
        return bannerCache.serve(request, speaker, language, key, () -> {
            i18n.setForCurrentRequest(language);
            return Templates.speakerBanner(speaker);
        });
    }

    @Path("/sponsor-banner")
    public TemplateInstance sponsorBanner(@RestPath Long id, @RestPath String language) {
        Sponsor sponsor = Sponsor_.repo().findById(id);
        notFoundIfNull(sponsor);
        i18n.setForCurrentRequest(language);
        return Templates.sponsorBanner(sponsor);
    }
    
    @Produces(Pdf.IMAGE_PNG)
    @Path("/sponsor-banner/{id}/{language}.png")
    public Response sponsorBannerImage(@RestPath Long id, @RestPath String language, Request request) {
        Sponsor sponsor = Sponsor_.repo().findById(id);
        notFoundIfNull(sponsor);
        BannerCache.Key key = bannerCache.key("sponsor", language).add(sponsor);
        return bannerCache.serve(request, sponsor, language, key, () -> {
            i18n.setForCurrentRequest(language);
            return Templates.sponsorBanner(sponsor);
        });
    }

    @Path("/talk-banner")
    public TemplateInstance talkBanner(@RestPath Long id, @RestPath String language) {
        Talk talk = Talk_.repo().findById(id);
        notFoundIfNull(talk);
        i18n.setForCurrentRequest(language);
        return Templates.talkBanner(talk);
    }

    @Produces(Pdf.IMAGE_PNG)
    @Path("/talk-banner/{id}/{language}.png")
    public Response talkBannerImage(@RestPath Long id, @RestPath String language, Request request) {
        Talk talk = Talk_.repo().findById(id);
        notFoundIfNull(talk);
        BannerCache.Key key = bannerCache.key("talk", language).add(talk);
        // the banner shows the speakers of the talk
        talk.speakers.forEach(key::add);
        return bannerCache.serve(request, talk, language, key, () -> {
            i18n.setForCurrentRequest(language);
            return Templates.talkBanner(talk);
        });
    }

}
