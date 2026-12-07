UPDATE setting SET setting_value = 'http://localhost:4011' WHERE setting_name = 'oidcAuthority';
UPDATE setting SET setting_value = 'biobank-portal-local' WHERE setting_name = 'oidcClientId';
UPDATE setting SET setting_value = 'openid profile email offline_access' WHERE setting_name = 'oidcScope';
