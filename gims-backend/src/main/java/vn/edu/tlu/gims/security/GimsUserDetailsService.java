package vn.edu.tlu.gims.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.edu.tlu.gims.entity.User;
import vn.edu.tlu.gims.repository.UserRepository;

@Service
public class GimsUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public GimsUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalized = username == null ? "" : username.trim();
        User user = userRepository.findByUsernameIgnoreCase(normalized)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + normalized));
        return new GimsUserDetails(user);
    }
}
