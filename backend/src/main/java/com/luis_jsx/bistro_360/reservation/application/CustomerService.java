package com.luis_jsx.bistro_360.reservation.application;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.luis_jsx.bistro_360.reservation.domain.Customer;
import com.luis_jsx.bistro_360.reservation.domain.CustomerRepository;

@Service
public class CustomerService {

	private final CustomerRepository customerRepository;

	public CustomerService(CustomerRepository customerRepository) {
		this.customerRepository = customerRepository;
	}

	/**
	 * Resuelve el cliente de una reserva: deduplica por email normalizado o
	 * teléfono E.164 (el más reciente gana) y solo actualiza la ficha cuando la
	 * reserva introduce datos nuevos.
	 */
	@Transactional
	public Customer resolve(String fullName, String rawEmail, String rawPhone) {
		String email = ContactNormalizer.normalizeEmail(rawEmail);
		String phone = ContactNormalizer.normalizePhone(rawPhone);
		if (email == null && phone == null) {
			throw new InvalidCustomerContactException();
		}

		Optional<Customer> byEmail = email != null
				? customerRepository.findFirstByEmailIgnoreCaseOrderByIdDesc(email)
				: Optional.empty();
		Optional<Customer> byPhone = phone != null
				? customerRepository.findFirstByPhoneOrderByIdDesc(phone)
				: Optional.empty();

		LocalDateTime now = LocalDateTime.now();
		Customer existing;
		if (byEmail.isPresent() && byPhone.isPresent() && !byEmail.get().getId().equals(byPhone.get().getId())) {
			// Coincidencia ambigua: gana el más reciente de los dos.
			existing = byEmail.get().getId().compareTo(byPhone.get().getId()) >= 0 ? byEmail.get() : byPhone.get();
		} else if (byEmail.isPresent()) {
			existing = byEmail.get();
		} else if (byPhone.isPresent()) {
			existing = byPhone.get();
		} else {
			existing = null;
		}

		if (existing == null) {
			return customerRepository.save(Customer.create(fullName.trim(), email, phone, now));
		}

		boolean changed = false;
		String newFullName = existing.getFullName();
		if (fullName != null && !fullName.trim().equals(existing.getFullName())) {
			newFullName = fullName.trim();
			changed = true;
		}
		if (email != null && !email.equals(existing.getEmail())) {
			changed = true;
		}
		if (phone != null && !phone.equals(existing.getPhone())) {
			changed = true;
		}
		String newEmail = email != null ? email : existing.getEmail();
		String newPhone = phone != null ? phone : existing.getPhone();
		if (newEmail == null && newPhone == null) {
			throw new InvalidCustomerContactException();
		}
		if (changed) {
			existing.replaceDetails(newFullName, newEmail, newPhone, now);
			return customerRepository.save(existing);
		}
		return existing;
	}
}
