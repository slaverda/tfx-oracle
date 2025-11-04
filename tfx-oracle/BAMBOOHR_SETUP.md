# BambooHR Integration Setup Guide

This guide explains how to configure BambooHR integration in the TFX Oracle application to fetch real developer data under your management.

## Prerequisites

1. **BambooHR Account**: You need access to your company's BambooHR instance
2. **Manager Role**: You must be a manager with developers reporting to you
3. **API Access**: Your BambooHR account must have API access enabled

## Getting Your BambooHR Credentials

### 1. API Key
- Log into your BambooHR account
- Go to **Settings** → **API Keys**
- Generate a new API key or use an existing one
- Copy the API key (it looks like: `a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6`)

### 2. Company Domain
- Your company domain is the subdomain in your BambooHR URL
- Example: If your BambooHR URL is `https://mycompany.bamboohr.com`
- Then your company domain is: `mycompany`

### 3. Manager ID
- This is your employee ID in BambooHR
- You can find it in your profile or ask your HR administrator
- It's usually a number like: `123` or `1001`

## Configuration Options

### Option 1: Properties File Configuration (Recommended)

1. Open the file: `ui/src/main/resources/application.properties`

2. Find the BambooHR section and uncomment the lines:
```properties
# BambooHR Configuration
bamboohr.api.key=YOUR_API_KEY_HERE
bamboohr.company.domain=YOUR_COMPANY_DOMAIN
bamboohr.manager.id=YOUR_MANAGER_ID
```

3. Replace the placeholder values with your actual credentials:
```properties
# BambooHR Configuration
bamboohr.api.key=a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6
bamboohr.company.domain=mycompany
bamboohr.manager.id=123
```

### Option 2: Direct Code Configuration

1. Open the file: `ui/src/main/java/com/tfx/oracle/ui/TfxOracleApplication.java`

2. Find the `configureBambooHR()` method

3. Replace the placeholder values:
```java
// Replace these with your actual credentials
apiKey = "a1b2c3d4e5f6g7h8i9j0k1l2m3n4o5p6";
companyDomain = "mycompany";
managerId = "123";
```

## What Happens After Configuration

Once configured, the application will:

1. **Fetch Developers**: Automatically retrieve all employees under your management
2. **Filter by Role**: Only include developers based on job titles and departments
3. **Store Locally**: Save all developer data in the local SQLite database
4. **Sync Attendance**: Fetch attendance metrics from BambooHR
5. **Enable Real Data**: Replace mock data with actual developer information

## Developer Filtering

The integration automatically filters employees to include only developers based on:

- **Job Titles**: Software Engineer, Developer, Programmer, etc.
- **Departments**: Engineering, Development, IT, Technology, etc.
- **Manager Relationship**: Only employees directly reporting to you

## Security Notes

- API keys are stored securely in the local SQLite database
- All communication with BambooHR uses HTTPS
- No sensitive data is logged or exposed

## Troubleshooting

### Common Issues

1. **"Failed to configure BambooHR"**
   - Check your API key is valid and active
   - Verify your company domain is correct
   - Ensure your manager ID exists in BambooHR

2. **"No developers found"**
   - Verify you have developers reporting to you in BambooHR
   - Check that their job titles/departments match the filter criteria
   - Confirm your manager ID is correct

3. **"API Authentication Failed"**
   - Your API key may be expired or revoked
   - Generate a new API key in BambooHR settings

### Testing Configuration

Run the application and check the console output:
- ✅ Success: "BambooHR integration configured and developers synced!"
- ❌ Error: Check the error message for specific issues
- ℹ️ Not configured: Follow this setup guide

## Support

If you encounter issues:
1. Check the application logs for detailed error messages
2. Verify your BambooHR credentials are correct
3. Ensure your BambooHR account has the necessary permissions
4. Contact your HR administrator for API access if needed
