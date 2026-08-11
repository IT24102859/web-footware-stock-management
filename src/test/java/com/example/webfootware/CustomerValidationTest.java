package com.example.webfootware;
import com.example.webfootware.entity.Customer;import jakarta.validation.*;import org.junit.jupiter.api.*;import java.time.LocalDate;import static org.assertj.core.api.Assertions.assertThat;
class CustomerValidationTest {private static Validator validator;@BeforeAll static void setup(){validator=Validation.buildDefaultValidatorFactory().getValidator();}
 @Test void acceptsBasicRetailCustomer(){assertThat(validator.validate(valid())).isEmpty();}
 @Test void rejectsInvalidContactAndBlankNames(){Customer c=valid();c.setFirstName(" ");c.setLastName(null);c.setPhone("abc");c.setEmail("invalid");assertThat(validator.validate(c)).extracting(v->v.getPropertyPath().toString()).contains("firstName","lastName","phone","email");}
 @Test void customerNormalizesWhitespaceBeforePersistence(){Customer c=valid();c.setFirstName("  John   Paul ");c.setLastName(" Doe  ");c.setEmail(" JOHN@EXAMPLE.COM ");c.create();assertThat(c.getFullName()).isEqualTo("John Paul Doe");assertThat(c.getEmail()).isEqualTo("john@example.com");}
 private Customer valid(){Customer c=new Customer();c.setFirstName("John");c.setLastName("Doe");c.setPhone("+94 77 123 4567");c.setEmail("john@example.com");c.setDateOfBirth(LocalDate.of(1990,1,1));return c;}}
