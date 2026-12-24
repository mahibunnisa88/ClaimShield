-- Insurance types and plans. Sample products and prices: edit them here or in the table.
INSERT INTO policy_types (name, description) VALUES
('HEALTH', 'Health insurance'),
('LIFE', 'Life insurance'),
('MOTOR', 'Motor insurance'),
('HOME', 'Home insurance'),
('TRAVEL', 'Travel insurance'),
('BUSINESS', 'Business insurance');

INSERT INTO insurance_plans (policy_type_id, code, name, description, coverage_amount, premium, term_years, min_age, max_age, popularity, benefits, exclusions, documents, claim_conditions) VALUES
((SELECT id FROM policy_types WHERE name = 'HEALTH'), 'family-health-secure', 'Family Health Secure', 'One shared cover for up to four family members.', 500000, 8000, 1, 18, 65, 98,
 'Hospital stays of 24 hours or more
Day-care treatment
Ambulance charges up to ₹2,000 a trip
One free health check-up each year',
 'Cosmetic treatment
Illness in the first 30 days, except accidents
Self-inflicted injury',
 'Identity proof
Age proof of each member
Recent medical reports',
 'Tell us within 48 hours of admission
Send the discharge summary and original bills'),
((SELECT id FROM policy_types WHERE name = 'HEALTH'), 'health-care-plus', 'Health Care Plus', 'Higher individual cover with a private room.', 1500000, 16500, 1, 18, 60, 81,
 'Private room in hospital
Bills 60 days before and 90 days after a stay
Doctor consultations by video
Cover grows 10% for each claim-free year',
 'Existing conditions in the first 24 months
Dental care, except after an accident
Experimental treatment',
 'Identity proof
Medical test report above age 45
Income proof',
 'Tell us 3 days before planned treatment
Send the discharge summary and original bills'),
((SELECT id FROM policy_types WHERE name = 'LIFE'), 'life-shield-term', 'Life Shield Term', 'A lump sum for your family at a fixed yearly premium.', 10000000, 12000, 20, 21, 55, 92,
 'Premium stays the same for the full term
Lump sum or monthly income for the nominee
Early payment on terminal illness
Optional accident benefit',
 'Suicide in the first 12 months
Facts not disclosed in the application',
 'Identity proof
Income proof
Medical test report
Nominee details',
 'The nominee files the claim
Send the death certificate and policy number'),
((SELECT id FROM policy_types WHERE name = 'LIFE'), 'future-income-life', 'Future Income Life', 'Life cover that also pays you an income after the term.', 2500000, 30000, 15, 18, 50, 64,
 'Guaranteed yearly income after year 15
Life cover from the first day
Loan against the policy after 3 years',
 'Suicide in the first 12 months
Surrender before 2 full years has no value',
 'Identity proof
Income proof
Nominee details',
 'Income is paid to your registered bank account
The nominee files the claim after a death'),
((SELECT id FROM policy_types WHERE name = 'MOTOR'), 'motor-shield', 'Motor Shield Comprehensive', 'Own damage, theft and third-party cover for your car.', 800000, 9500, 1, 18, 75, 95,
 'Accident repairs
Theft and fire
Third-party injury and property
Roadside help',
 'Driving without a valid licence
Driving after drinking
Normal wear and tear',
 'Registration certificate
Driving licence
Previous policy, if any',
 'Report the incident before starting repairs
A police report is needed for theft or injury'),
((SELECT id FROM policy_types WHERE name = 'MOTOR'), 'motor-third-party', 'Motor Third-Party Basic', 'The basic cover for injury or damage you cause to others.', 300000, 3200, 1, 18, 75, 70,
 'Injury to other people
Damage to other people’s property
Legal costs of a covered case',
 'Damage to your own vehicle
Driving without a valid licence',
 'Registration certificate
Driving licence',
 'A police report is needed
Do not settle privately before telling us'),
((SELECT id FROM policy_types WHERE name = 'HOME'), 'home-protect', 'Home Protect', 'Cover for the building and the things inside it.', 4000000, 5200, 1, 21, 80, 77,
 'Fire, flood, storm and earthquake
Burglary
Rent for another home during repairs
Appliance breakdown',
 'Damage that built up over time
Cash and coins
A home left empty for over 60 days',
 'Identity proof
Ownership or rent agreement
List of high-value items',
 'Keep photos of the damage
A police report is needed for burglary'),
((SELECT id FROM policy_types WHERE name = 'HOME'), 'home-contents', 'Renter’s Contents Cover', 'For tenants: covers your belongings, not the building.', 600000, 1900, 1, 18, 80, 55,
 'Furniture and electronics
Burglary
Accidental damage to the owner’s fittings',
 'The building itself
Cash and coins
Items used for business',
 'Identity proof
Rent agreement',
 'Keep bills for items over ₹20,000
A police report is needed for burglary'),
((SELECT id FROM policy_types WHERE name = 'TRAVEL'), 'travel-world', 'Travel World', 'Medical and trip cover for journeys abroad.', 2500000, 2400, 1, 1, 70, 88,
 'Emergency medical care abroad
Lost or delayed baggage
Trip cancellation
Lost passport help',
 'Travel against medical advice
Adventure sports, unless added
Unattended belongings',
 'Passport
Travel tickets
Visa, if required',
 'Call the helpline before hospital admission
Get a written report from the airline for lost bags'),
((SELECT id FROM policy_types WHERE name = 'TRAVEL'), 'travel-india', 'Travel India', 'Low-cost cover for trips within India.', 300000, 600, 1, 1, 75, 60,
 'Accident treatment
Missed connections
Baggage loss on flights and trains',
 'Trips longer than 30 days
Existing medical conditions',
 'Identity proof
Travel tickets',
 'Claim within 15 days of returning
Send tickets and bills'),
((SELECT id FROM policy_types WHERE name = 'BUSINESS'), 'shop-secure', 'Shop Secure', 'Stock and premises cover for shops and small stores.', 2000000, 11000, 1, 21, 75, 73,
 'Fire and burglary
Stock and equipment
Money in transit
Injury to a customer on the premises',
 'Stock past its expiry date
Theft by staff without a police report',
 'Business registration
Stock statement
Premises proof',
 'Keep stock records up to date
Send photos and a stock list with the claim'),
((SELECT id FROM policy_types WHERE name = 'BUSINESS'), 'office-complete', 'Office Complete', 'Property, equipment and liability cover for offices.', 7500000, 28000, 1, 21, 75, 68,
 'Computers and equipment
Public liability
Lost income after a covered event
Staff accident cover',
 'Losses from unlicensed software
Planned maintenance',
 'Business registration
Equipment list
Staff count',
 'Tell us within 7 days
Send invoices and repair estimates');
