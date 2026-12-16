package ECom.ec_proj.user;

import ECom.ec_proj.address.AddressRepository;
import ECom.ec_proj.cart.CartRepository;
import ECom.ec_proj.order.OrderRepository;
import ECom.ec_proj.user.dto.UpdateUserRequest;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       OrderRepository orderRepository, CartRepository cartRepository,
                       AddressRepository addressRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
    }

    /** Creates a customer account. The password is stored as a bcrypt hash, never in plain text. */
    @Transactional
    public User registerUser(String username, String email, String rawPassword) {
        String cleanUsername = username.trim();
        String cleanEmail = email.trim();

        if (userRepository.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken.");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        User user = new User(cleanUsername, cleanEmail, passwordEncoder.encode(rawPassword));
        return userRepository.save(user);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional
    public User updateUserProfile(Long id, UpdateUserRequest request) {
        User user = getUserById(id);

        String newEmail = request.email() == null ? "" : request.email().trim();
        if (!newEmail.isEmpty() && !newEmail.equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmailIgnoreCase(newEmail)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
            }
            user.setEmail(newEmail);
        }

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
            }
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }

        return userRepository.save(user);
    }

    public List<User> getAllUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional
    public User setAdminStatus(Long id, boolean isAdmin) {
        User user = getUserById(id);
        user.setAdmin(isAdmin);
        return userRepository.save(user);
    }

    /** Customers with orders are kept, so the order history stays complete. */
    @Transactional
    public void deleteUser(Long id) {
        User user = getUserById(id);
        if (orderRepository.existsByUserId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This user has orders and cannot be deleted.");
        }
        cartRepository.findByUserId(id).ifPresent(cartRepository::delete);
        addressRepository.deleteAll(addressRepository.findByUserId(id));
        userRepository.delete(user);
    }
}
