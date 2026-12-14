package util;

import model.User_;
import io.quarkiverse.renarde.security.RenardeUser;
import io.quarkiverse.renarde.security.RenardeUserProvider;
import jakarta.enterprise.context.ApplicationScoped;
import model.User;

@ApplicationScoped
public class UserProvider implements RenardeUserProvider {

	@Override
	public RenardeUser findUser(String tenantId, String authId) {
		return User_.repo().findByUsername(authId).orElse(null);
	}

}
