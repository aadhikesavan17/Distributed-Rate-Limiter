-- KEYS[1] = Redis key for this client (e.g., "rate_limit:user_101")
-- ARGV[1] = capacity (max tokens, e.g., 10)
-- ARGV[2] = refillRatePerSecond (e.g., 2.0)
-- ARGV[3] = currentTimeMillis (sent from Java)

local key = KEYS[1]
local capacity = tonumber(ARGV[1])
local refill_rate = tonumber(ARGV[2])
local now_millis = tonumber(ARGV[3])

-- 1. Fetch current tokens and last_refill timestamp from Redis Hash
local bucket = redis.call('HMGET', key, 'tokens', 'last_refill')
local available_tokens = tonumber(bucket[1])
local last_refill = tonumber(bucket[2])

-- 2. If user is calling for the first time, initialize a full bucket
if available_tokens == nil then
    available_tokens = capacity
    last_refill = now_millis
end

-- 3. Lazy Refill Math (identical to Step 2's refill() method!)
local elapsed_seconds = math.max(0, (now_millis - last_refill) / 1000.0)
local tokens_to_add = elapsed_seconds * refill_rate
available_tokens = math.min(capacity, available_tokens + tokens_to_add)

-- 4. Try to consume 1 token
local allowed = 0
local retry_after_seconds = 0

if available_tokens >= 1.0 then
    available_tokens = available_tokens - 1.0
    allowed = 1
else
    local tokens_needed = 1.0 - available_tokens
    retry_after_seconds = math.ceil(tokens_needed / refill_rate)
end

-- 5. Save updated state back to Redis & set auto-expiration (TTL) so idle keys don't leak RAM
redis.call('HMSET', key, 'tokens', available_tokens, 'last_refill', now_millis)
local ttl_seconds = math.ceil((capacity / refill_rate) * 2)
redis.call('EXPIRE', key, ttl_seconds)

-- 6. Return [allowed (1 or 0), remainingTokens, retryAfterSeconds]
return { allowed, math.floor(available_tokens), retry_after_seconds }