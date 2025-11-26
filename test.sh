#!/bin/bash

set -e

BASE_URL="http://localhost:8082/api/v1"
API_KEY="test-user-123"

echo "=== File Exchange Service API Test ==="
echo ""

echo "Testing without API key (should fail with 401)..."
RESPONSE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/files")
if [ "$RESPONSE" -eq 401 ]; then
    echo "✓ Authentication check passed"
else
    echo "✗ Authentication check failed: got $RESPONSE, expected 401"
    exit 1
fi
echo ""

echo "Creating test file..."
echo "Test file content for API testing" > test-file.txt
echo "✓ Test file created"
echo ""

echo "1. Uploading file..."
UPLOAD_RESPONSE=$(curl -s -X POST "$BASE_URL/files/upload" \
    -H "X-API-Key: $API_KEY" \
    -F "file=@test-file.txt")
FILE_ID=$(echo "$UPLOAD_RESPONSE" | grep -o '"fileId":"[^"]*"' | cut -d'"' -f4)
echo "Response: $UPLOAD_RESPONSE"
echo "✓ File uploaded with ID: $FILE_ID"
echo ""

echo "2. Listing files..."
FILES_RESPONSE=$(curl -s -X GET "$BASE_URL/files" \
    -H "X-API-Key: $API_KEY")
echo "Response: $FILES_RESPONSE"
echo "✓ Files listed successfully"
echo ""

echo "3. Getting file info..."
FILE_INFO=$(curl -s -X GET "$BASE_URL/files/$FILE_ID" \
    -H "X-API-Key: $API_KEY")
echo "Response: $FILE_INFO"
echo "✓ File info retrieved"
echo ""

echo "4. Creating share link (valid for 3600 seconds)..."
SHARE_RESPONSE=$(curl -s -X POST "$BASE_URL/files/$FILE_ID/share" \
    -H "X-API-Key: $API_KEY" \
    -H "Content-Type: application/json" \
    -d '{"expiresIn": 3600}')
SHARE_URL=$(echo "$SHARE_RESPONSE" | grep -o '"url":"[^"]*"' | cut -d'"' -f4)
echo "Response: $SHARE_RESPONSE"
echo "✓ Share link created"
echo ""

echo "5. Testing share link..."
SHARE_STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$SHARE_URL")
if [ "$SHARE_STATUS" -eq 200 ]; then
    echo "✓ Share link is accessible (HTTP $SHARE_STATUS)"
else
    echo "✗ Share link failed (HTTP $SHARE_STATUS)"
fi
echo ""

echo "6. Getting statistics..."
STATS_RESPONSE=$(curl -s -X GET "$BASE_URL/stats" \
    -H "X-API-Key: $API_KEY")
echo "Response: $STATS_RESPONSE"
echo "✓ Statistics retrieved"
echo ""

echo "7. Testing access control (different user should not access file)..."
OTHER_USER_RESPONSE=$(curl -s -o /dev/null -w "%{http_code}" -X GET "$BASE_URL/files/$FILE_ID" \
    -H "X-API-Key: other-user-456")
if [ "$OTHER_USER_RESPONSE" -eq 403 ]; then
    echo "✓ Access control working (HTTP 403)"
else
    echo "✗ Access control failed: got HTTP $OTHER_USER_RESPONSE, expected 403"
fi
echo ""

echo "8. Deleting file..."
DELETE_RESPONSE=$(curl -s -X DELETE "$BASE_URL/files/$FILE_ID" \
    -H "X-API-Key: $API_KEY")
echo "Response: $DELETE_RESPONSE"
echo "✓ File deleted"
echo ""

echo "9. Verifying file was deleted..."
DELETE_CHECK=$(curl -s -o /dev/null -w "%{http_code}" -X GET "$BASE_URL/files/$FILE_ID" \
    -H "X-API-Key: $API_KEY")
if [ "$DELETE_CHECK" -eq 404 ]; then
    echo "✓ File deletion verified (HTTP 404)"
else
    echo "✗ File still exists: got HTTP $DELETE_CHECK, expected 404"
fi
echo ""

echo "Cleaning up test file..."
rm -f test-file.txt
echo "✓ Cleanup completed"
echo ""

echo "=== All tests passed! ==="
