// The address inputs, shared by the address book and checkout (A4, A5).
const FIELDS = [
    ["street", "Street", true],
    ["houseNumber", "House number", true],
    ["apartment", "Apartment (optional)", false],
    ["city", "City", true],
    ["postalCode", "Postal code", true],
    ["country", "Country", true],
];

export default function AddressFields({ address, onChange }) {
    return (
        <div className="address-fields">
            {FIELDS.map(([name, label, required]) => (
                <label key={name}>
                    {label}
                    <input
                        required={required}
                        maxLength={100}
                        value={address[name]}
                        onChange={(e) => onChange({ ...address, [name]: e.target.value })}
                    />
                </label>
            ))}
        </div>
    );
}
