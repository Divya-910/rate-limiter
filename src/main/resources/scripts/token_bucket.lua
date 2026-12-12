-- KEYS[1] = bucket key
-- ARGV[1] = capacity (max tokens)
-- ARGV[2] = refill rate (tokens per second)
-- ARGV[3] = current timestamp in milliseconds

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refillRatePerSec = tonumber(ARGV[2])
local now = tonumber(ARGV[3])

local bucket = redis.call('HMGET', key, 'tokens', 'lastRefill')
local tokens = tonumber(bucket[1])
local lastRefill = tonumber(bucket[2])

if tokens == nil then
    -- first request for this client, start full
    tokens = capacity
    lastRefill = now
end

-- calculate how many tokens to add since last refill
local elapsedSeconds = (now - lastRefill) / 1000
local refillAmount = elapsedSeconds * refillRatePerSec
tokens = math.min(capacity, tokens + refillAmount)

local allowed = 0
if tokens >= 1 then
    tokens = tokens - 1
    allowed = 1
end

redis.call('HMSET', key, 'tokens', tokens, 'lastRefill', now)
redis.call('EXPIRE', key, 3600)  -- cleanup if client goes inactive

return { allowed, tostring(tokens) }