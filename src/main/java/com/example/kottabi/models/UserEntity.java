package com.example.kottabi.models;

import com.example.kottabi.enums.Role;
import java.time.Instant;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.IdGeneratorType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;


@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
public class UserEntity implements UserDetails {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;
	@Column(name = "user_name")
	private String username;
	private String nom;
	private String prenom;
	private String email;
	private String tel;
	private String password;
	/** Set when an admin creates the account (generated password); cleared by changePassword. */
	@Column(name = "must_change_password", nullable = false)
	private boolean mustChangePassword;
	@Enumerated(value = EnumType.STRING)
	private Role role;
	/** "Forgot password" code: BCrypt hash, expiry and wrong tries (see UserPasswordServiceImpl). */
	@Column(name = "reset_code_hash")
	private String resetCodeHash;
	@Column(name = "reset_code_expires_at")
	private Instant resetCodeExpiresAt;
	@Column(name = "reset_code_attempts", nullable = false)
	private int resetCodeAttempts;




	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {

		return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
	}

	@Override
	public String getUsername() {
		return username;
	}


}
