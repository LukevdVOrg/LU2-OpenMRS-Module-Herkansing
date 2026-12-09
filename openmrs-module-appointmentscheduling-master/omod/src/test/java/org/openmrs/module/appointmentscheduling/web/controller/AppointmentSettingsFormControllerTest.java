package org.openmrs.module.appointmentscheduling.web.controller;

import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.openmrs.GlobalProperty;
import org.openmrs.PersonAttributeType;
import org.openmrs.VisitType;
import org.openmrs.api.context.Context;
import org.openmrs.module.appointmentscheduling.AppointmentUtils;
import org.openmrs.web.WebConstants;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AppointmentSettingsFormControllerTest extends BaseModuleWebContextSensitiveTest {

	private AppointmentSettingsFormController controller;

	@Before
	public void setUp() throws Exception {
		executeDataSet("standardWebAppointmentTestDataset.xml");
		Context.authenticate("admin", "test");
		controller = new AppointmentSettingsFormController();
		saveProperty(AppointmentUtils.GP_DEFAULT_VISIT_TYPE, "1");
		saveProperty(AppointmentUtils.GP_PATIENT_PHONE_NUMBER, "8");
		saveProperty(AppointmentUtils.GP_DEFAULT_APPOINTMENTS_MANAGE_REFRESH, "60");
		saveProperty(AppointmentUtils.GP_DEFAULT_TIME_SLOT_DURATION, "60");
		saveProperty(AppointmentUtils.GP_HIDE_END_VISITS_BUTTONS, "true");
		saveProperty(AppointmentUtils.GP_CLEAN_OPEN_APPOINTMENTS, "false");
	}

	@Test
	public void getVisitTypeList_shouldExcludeRetiredTypes() {
		List<VisitType> visitTypes = controller.getVisitTypeList(null);

		assertFalse(visitTypes.isEmpty());
		for (VisitType visitType : visitTypes) {
			assertFalse(visitType.isRetired());
		}
	}

	@Test
	public void getSelectedVisitType_shouldUseDefaultWhenNoSelectionIsProvided() {
		VisitType expected = Context.getVisitService().getVisitType(
		        Integer.valueOf(Context.getAdministrationService().getGlobalProperty(AppointmentUtils.GP_DEFAULT_VISIT_TYPE)));

		assertEquals(expected, controller.getSelectedVisitType(null));
	}

	@Test
	public void getSelectedVisitType_shouldReturnProvidedSelection() {
		VisitType selected = Context.getVisitService().getVisitType(1);

		assertEquals(selected, controller.getSelectedVisitType(selected));
	}

	@Test
	public void getPersonAttributeList_shouldReturnConfiguredAttributes() {
		assertNotNull(controller.gePersonAtttributeList(null));
	}

	@Test
	public void getSelectedPersonAttributeType_shouldReturnProvidedSelection() {
		PersonAttributeType selected = Context.getPersonService().getPersonAttributeType(8);

		assertEquals(selected, controller.getSelectedPersonAttributeType(selected));
	}

	@Test
	public void settingValueGetters_shouldValidateAndReturnProvidedValues() {
		assertEquals("90", controller.getRefreshInterval("90"));
		assertEquals("", controller.getRefreshInterval("not-a-number"));
		assertEquals("30", controller.getDefaultSlotDuration("30"));
		assertEquals("", controller.getDefaultSlotDuration("not-a-number"));
		assertEquals("false", controller.getHideEndVisit("false"));
		assertEquals("true", controller.getDefaultCleanOpenAppointmentsValue("true"));
	}

	@Test
	public void onSubmit_shouldRejectNonNumericDuration() throws Exception {
		MockHttpServletRequest request = settingsRequest();

		String view = submit(request, "not-a-number", "60", "1");

		assertEquals(null, view);
		assertEquals("appointmentscheduling.Appointment.settings.error.time",
		        request.getSession().getAttribute(WebConstants.OPENMRS_ERROR_ATTR));
	}

	@Test
	public void onSubmit_shouldRejectRefreshIntervalBelowMinimum() throws Exception {
		MockHttpServletRequest request = settingsRequest();

		String view = submit(request, "30", "30", "1");

		assertEquals(null, view);
		assertEquals("appointmentscheduling.Appointment.settings.error.minRefreshInterval",
		        request.getSession().getAttribute(WebConstants.OPENMRS_ERROR_ATTR));
	}

	@Test
	public void onSubmit_shouldSaveSettingsWithRefreshEnabledAndDisabled() throws Exception {
		MockHttpServletRequest enabledRequest = settingsRequest();

		String enabledView = submit(enabledRequest, "30", "90", "1");

		assertEquals("redirect:/admin/index.htm", enabledView);
		assertEquals("appointmentscheduling.Appointment.settings.notification.saved",
		        enabledRequest.getSession().getAttribute(WebConstants.OPENMRS_MSG_ATTR));
		assertEquals("90", propertyValue(AppointmentUtils.GP_DEFAULT_APPOINTMENTS_MANAGE_REFRESH));
		assertEquals("30", propertyValue(AppointmentUtils.GP_DEFAULT_TIME_SLOT_DURATION));

		MockHttpServletRequest disabledRequest = settingsRequest();
		String disabledView = submit(disabledRequest, "45", null, "0");

		assertEquals("redirect:/admin/index.htm", disabledView);
		assertEquals("-1", propertyValue(AppointmentUtils.GP_DEFAULT_APPOINTMENTS_MANAGE_REFRESH));
		assertEquals("45", propertyValue(AppointmentUtils.GP_DEFAULT_TIME_SLOT_DURATION));
	}

	private MockHttpServletRequest settingsRequest() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("save", "Save");
		return request;
	}

	private String submit(MockHttpServletRequest request, String duration, String delay, String radio) throws Exception {
		VisitType visitType = Context.getVisitService().getVisitType(1);
		PersonAttributeType attributeType = Context.getPersonService().getPersonAttributeType(8);
		return controller.onSubmit(request, visitType, attributeType, duration, delay, radio, "true", "false");
	}

	private String propertyValue(String propertyName) {
		GlobalProperty property = Context.getAdministrationService().getGlobalPropertyObject(propertyName);
		return property.getPropertyValue();
	}

	private void saveProperty(String propertyName, String value) {
		GlobalProperty property = new GlobalProperty();
		property.setProperty(propertyName);
		property.setPropertyValue(value);
		Context.getAdministrationService().saveGlobalProperty(property);
	}
}
