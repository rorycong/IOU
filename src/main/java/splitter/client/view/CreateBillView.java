package splitter.client.view;

import splitter.client.controller.BillActionController;
import splitter.client.model.BillFormModel;
import splitter.shared.Formatting;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * represents a view that displays the create bill form and handles user inputs for bill creation
 */
public class CreateBillView {
    private final BillActionController controller;
    private final BillFormModel form;

    /**
     * represents a snapshot of an individual member's weight field state
     */
    public static class WeightField {
        public final String memberName;
        public final String value;
        public final boolean hasError;

        /**
         * constructs a weight field state with the specified member name, value string, and error flag
         *
         * @param memberName the name of the group member
         * @param value the weight text input value
         * @param hasError true if the weight text is invalid, false otherwise
         */
        public WeightField(String memberName, String value, boolean hasError) {
            this.memberName = memberName;
            this.value = value;
            this.hasError = hasError;
        }
    }

    private String description = "";
    private String amountText = "";
    private String dateText = "";
    private String weightSumFormatted = "0.00";
    private boolean weightSumError = false;
    private boolean createEnabled = false;
    private final List<WeightField> weightFields = new ArrayList<>();

    /**
     * constructs a create bill view bound to the specified controller and form model
     *
     * @param controller the bill action controller handling form events
     * @param form the form model maintaining input values and validation state
     * @throws NullPointerException if controller or form is null
     */
    public CreateBillView(BillActionController controller, BillFormModel form) {
        this.controller = Objects.requireNonNull(controller, "BillActionController cannot be null");
        this.form = Objects.requireNonNull(form, "BillFormModel cannot be null");
        this.form.addListener(this::refresh);
        refresh();
    }

    /**
     * updates the cached form fields and weight list from the underlying form model
     */
    public void refresh() {
        this.description = form.getDescription();
        this.amountText = form.getAmountText();
        this.dateText = form.getDateText();

        weightFields.clear();
        for (String name : form.getWeightRowNames()) {
            String val = form.getWeightText(name);
            boolean err = form.hasWeightError(name);
            weightFields.add(new WeightField(name, val, err));
        }

        int sumHundredths = form.getWeightSumHundredths();
        if (sumHundredths >= 0) {
            this.weightSumFormatted = Formatting.formatWeight(sumHundredths);
            this.weightSumError = sumHundredths != 100;
        } else {
            this.weightSumFormatted = "Error";
            this.weightSumError = true;
        }

        this.createEnabled = form.isSubmitEnabled();
    }

    /**
     * handles changes in form input fields and notifies the controller
     *
     * @param fieldName the name of the field being changed ("description", "amount", "date", or "weight")
     * @param memberNameOrNull the member name if the field is a weight row, or null otherwise
     * @param text the new text value entered into the field
     */
    public void onFieldChanged(String fieldName, String memberNameOrNull, String text) {
        if ("description".equalsIgnoreCase(fieldName)) {
            controller.descriptionChanged(text);
        } else if ("amount".equalsIgnoreCase(fieldName)) {
            controller.amountChanged(text);
        } else if ("date".equalsIgnoreCase(fieldName)) {
            controller.dateChanged(text);
        } else if ("weight".equalsIgnoreCase(fieldName) && memberNameOrNull != null) {
            controller.weightChanged(memberNameOrNull, text);
        }
    }

    /**
     * requests the controller to distribute weights equally among all group members
     */
    public void onSplitEquallyClicked() {
        controller.splitEquallyRequested();
    }

    /**
     * triggers bill creation through the controller if the create button is enabled
     */
    public void onCreateClicked() {
        if (isCreateEnabled()) {
            controller.createBillRequested();
        }
    }

    /**
     * returns the current description input text
     *
     * @return the description string
     */
    public String getDescription() {
        return description;
    }

    /**
     * returns the current amount input text
     *
     * @return the amount text string
     */
    public String getAmountText() {
        return amountText;
    }

    /**
     * returns the current date input text
     *
     * @return the date text string
     */
    public String getDateText() {
        return dateText;
    }

    /**
     * returns the formatted sum of all entered weights or an error indicator
     *
     * @return the formatted weight sum string
     */
    public String getWeightSumFormatted() {
        return weightSumFormatted;
    }

    /**
     * returns whether the sum of the weights has a validation error
     *
     * @return true if the weight sum is invalid or does not equal 100%, false otherwise
     */
    public boolean isWeightSumError() {
        return weightSumError;
    }

    /**
     * returns whether the create bill action is currently enabled
     *
     * @return true if all form fields and weights are valid, false otherwise
     */
    public boolean isCreateEnabled() {
        return createEnabled;
    }

    /**
     * returns the list of weight field view representations for all members
     *
     * @return the list of weight field representations
     */
    public List<WeightField> getWeightFields() {
        return weightFields;
    }
}
