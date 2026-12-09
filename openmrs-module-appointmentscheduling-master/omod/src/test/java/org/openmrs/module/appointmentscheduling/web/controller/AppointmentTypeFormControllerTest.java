package org.openmrs.module.appointmentscheduling.web.controller;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.AppointmentType;
import org.openmrs.module.appointmentscheduling.api.AppointmentService;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AppointmentTypeFormControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentTypeFormController controller;

	private AppointmentService appointmentService;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		Context.authenticate("admin", "test");
		controller = new AppointmentTypeFormController();
		appointmentService = Context.getService(AppointmentService.class);
	}

	@Test
	public void getAppointmentType_shouldReturnExistingTypeWhenIdIsProvided() {
		AppointmentType appointmentType = controller.getAppointmentType(1);

		assertEquals(Integer.valueOf(1), appointmentType.getId());
	}

	@Test
	public void getAppointmentType_shouldReturnNewTypeWhenIdIsMissing() {
		AppointmentType appointmentType = controller.getAppointmentType(null);

		assertNotNull(appointmentType);
		assertNull(appointmentType.getId());
	}

	@Test
	public void onSubmit_shouldSaveValidAppointmentType() throws Exception {
		AppointmentType appointmentType = new AppointmentType("Controller test type", "Description", 30);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");

		String view = controller.onSubmit(request, appointmentType, result);

		assertEquals("redirect:appointmentTypeList.list", view);
		assertNotNull(appointmentType.getId());
		assertEquals("Controller test type", appointmentService.getAppointmentType(appointmentType.getId()).getName());
	}

	@Test
	public void onSubmit_shouldNotSaveAppointmentTypeWithInvalidDuration() throws Exception {
		AppointmentType appointmentType = new AppointmentType("Invalid duration type", "Description", 0);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");

		String view = controller.onSubmit(request, appointmentType, result);

		assertNull(view);
		assertTrue(result.hasErrors());
		assertNull(appointmentType.getId());
	}

	@Test
	public void onSubmit_shouldNotSaveAppointmentTypeWithDuplicateName() throws Exception {
		AppointmentType appointmentType = new AppointmentType("Initial HIV Clinic Appointment", "Description", 30);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");

		String view = controller.onSubmit(request, appointmentType, result);

		assertNull(view);
		assertNotNull(result.getFieldError("name"));
		assertNull(appointmentType.getId());
	}

	@Test
	public void onSubmit_shouldRequireRetireReasonForExistingType() throws Exception {
		AppointmentType appointmentType = appointmentService.getAppointmentType(1);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("retire", "Retire");

		String view = controller.onSubmit(request, appointmentType, result);

		assertNull(view);
		assertTrue(result.hasErrors());
		assertFalse(appointmentService.getAppointmentType(1).isRetired());
	}

	@Test
	public void onSubmit_shouldRetireTypeWhenReasonIsProvided() throws Exception {
		AppointmentType appointmentType = appointmentService.getAppointmentType(1);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("retire", "Retire");
		request.addParameter("retireReason", "No longer offered");

		String view = controller.onSubmit(request, appointmentType, result);

		assertEquals("redirect:appointmentTypeList.list", view);
		AppointmentType savedType = appointmentService.getAppointmentType(1);
		assertTrue(savedType.isRetired());
		assertEquals("No longer offered", savedType.getRetireReason());
	}

	@Test
	public void onSubmit_shouldUnretireRetiredType() throws Exception {
		AppointmentType appointmentType = appointmentService.getAppointmentType(4);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("unretire", "Unretire");

		String view = controller.onSubmit(request, appointmentType, result);

		assertEquals("redirect:appointmentTypeList.list", view);
		assertFalse(appointmentService.getAppointmentType(4).isRetired());
	}

	@Test
	public void onSubmit_shouldPurgeUnusedRetiredType() throws Exception {
		AppointmentType appointmentType = appointmentService.getAppointmentType(4);
		BeanPropertyBindingResult result = new BeanPropertyBindingResult(appointmentType, "appointmentType");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("purge", "Purge");

		String view = controller.onSubmit(request, appointmentType, result);

		assertEquals("redirect:appointmentTypeList.list", view);
		assertNull(appointmentService.getAppointmentType(4));
	}

}
